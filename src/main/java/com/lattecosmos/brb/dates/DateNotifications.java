package com.lattecosmos.brb.dates;

import com.lattecosmos.brb.config.AppProperties;
import com.lattecosmos.brb.config.Secrets;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * All date-plan emails:
 *  - "new date" (with a .ics attachment) and "cancelled" — right after the change is committed
 *  - reminders the day before and 2 hours before — checked once a minute
 */
@Component
public class DateNotifications {

    private final Mailer mailer;
    private final ContactService contacts;
    private final DatePlanRepository repository;
    private final DatePlanService dates;
    private final DateEmails emails;
    private final Clock clock;

    public DateNotifications(Mailer mailer, ContactService contacts, DatePlanRepository repository,
                             DatePlanService dates, AppProperties props, Secrets secrets, Clock clock) {
        this.mailer = mailer;
        this.contacts = contacts;
        this.repository = repository;
        this.dates = dates;
        this.clock = clock;
        String link = (props.publicUrl() == null || props.publicUrl().isBlank())
                ? null
                : props.publicUrl().replaceAll("/+$", "") + "/?k=" + secrets.viewerKey();
        this.emails = new DateEmails(ZoneId.of(props.timezone()), link);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCreated(DateEvents.Created e) {
        mailer.send(contacts.recipients(),
                emails.created(e.event(), dates.nameOf(e.by())),
                IcsWriter.single(e.event(), clock.instant()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCancelled(DateEvents.Cancelled e) {
        mailer.send(contacts.recipients(), emails.cancelled(e.event(), dates.nameOf(e.by())), null);
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    @Transactional
    public void sendDueReminders() {
        Instant now = clock.instant();
        List<DateEmails.Email> toSend = new ArrayList<>();
        List<DatePlan> candidates = repository.findByStartAtBetweenAndRemindedSoonFalse(
                now.minusSeconds(60), now.plus(ReminderPolicy.DAY_BEFORE).plusSeconds(60));
        for (DatePlan plan : candidates) {
            ReminderPolicy.Decision d = ReminderPolicy.decide(plan.getStartAt(), plan.flags(), now);
            plan.applyFlags(d.flags());
            if (d.send() != null) {
                toSend.add(emails.reminder(plan.toEvent(), d.send()));
            }
        }
        if (!toSend.isEmpty()) {
            List<String> to = contacts.recipients();
            toSend.forEach(email -> mailer.send(to, email, null));
        }
    }
}
