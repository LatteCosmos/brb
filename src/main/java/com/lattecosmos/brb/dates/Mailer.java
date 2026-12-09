package com.lattecosmos.brb.dates;

import com.lattecosmos.brb.config.AppProperties;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sends emails in the background (@Async), so a slow mail provider never slows down the page.
 *
 * Three modes, picked automatically:
 *  1. BREVO_API_KEY set     → Brevo's HTTPS API (works on hosts that block SMTP ports)
 *  2. SPRING_MAIL_HOST set  → plain SMTP (handy locally, e.g. Gmail with an app password)
 *  3. neither               → the email is printed to the log
 */
@Component
public class Mailer {

    private static final Logger log = LoggerFactory.getLogger(Mailer.class);
    private static final String BREVO_SEND_URL = "https://api.brevo.com/v3/smtp/email";

    private final ObjectProvider<JavaMailSender> smtpProvider;
    private final String brevoApiKey;
    private final String from;
    private final String fromName;
    private final RestClient http = RestClient.create();

    public Mailer(ObjectProvider<JavaMailSender> smtpProvider, AppProperties props,
                  @Value("${spring.mail.username:}") String smtpUsername) {
        this.smtpProvider = smtpProvider;
        this.brevoApiKey = props.brevoApiKey();
        this.from = notBlank(props.mailFrom()) ? props.mailFrom() : smtpUsername;
        this.fromName = notBlank(props.mailFromName()) ? props.mailFromName() : "brb";
    }

    @Async
    public void send(List<String> to, DateEmails.Email email, String icsAttachment) {
        if (to.isEmpty()) {
            log.info("No email addresses saved yet — skipped: {}", email.subject());
            return;
        }
        try {
            if (notBlank(brevoApiKey)) {
                sendWithBrevo(to, email, icsAttachment);
            } else if (smtpProvider.getIfAvailable() != null) {
                sendWithSmtp(smtpProvider.getIfAvailable(), to, email, icsAttachment);
            } else {
                log.info("[email not configured] to={} subject={}\n{}", to, email.subject(), email.body());
                return;
            }
            log.info("Email sent to {}: {}", to, email.subject());
        } catch (Exception e) {
            log.warn("Could not send '{}': {}", email.subject(), e.getMessage());
        }
    }

    private void sendWithBrevo(List<String> to, DateEmails.Email email, String ics) {
        if (!notBlank(from)) {
            throw new IllegalStateException("MAIL_FROM must be set to a sender verified in Brevo");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sender", Map.of("name", fromName, "email", from));
        body.put("to", to.stream().map(address -> Map.of("email", address)).toList());
        body.put("subject", email.subject());
        body.put("textContent", email.body());
        if (ics != null) {
            String base64 = Base64.getEncoder().encodeToString(ics.getBytes(StandardCharsets.UTF_8));
            body.put("attachment", List.of(Map.of("name", "date.ics", "content", base64)));
        }
        http.post()
                .uri(BREVO_SEND_URL)
                .header("api-key", brevoApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity();
    }

    private void sendWithSmtp(JavaMailSender sender, List<String> to, DateEmails.Email email, String ics)
            throws Exception {
        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, ics != null, "UTF-8");
        if (notBlank(from)) {
            helper.setFrom(from, fromName);
        }
        helper.setTo(to.toArray(String[]::new));
        helper.setSubject(email.subject());
        helper.setText(email.body(), false);
        if (ics != null) {
            helper.addAttachment("date.ics",
                    new ByteArrayResource(ics.getBytes(StandardCharsets.UTF_8)),
                    "text/calendar; charset=UTF-8; method=PUBLISH");
        }
        sender.send(message);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
