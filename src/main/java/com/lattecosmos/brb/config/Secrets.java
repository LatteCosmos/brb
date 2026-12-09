package com.lattecosmos.brb.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Holds the two secrets of the app:
 * <ul>
 *   <li>owner token  – lets ME change my status (sent as "Authorization: Bearer ...")</li>
 *   <li>viewer key   – lives in the link I share, lets HIM view the page and send pokes</li>
 * </ul>
 * If an env var is missing (handy for a first local run) a random value is generated and printed.
 * Generated values change on every restart, so set real env vars before wiring up iPhone Shortcuts.
 */
@Component
public class Secrets {

    private static final Logger log = LoggerFactory.getLogger(Secrets.class);

    private final String ownerToken;
    private final String viewerKey;

    public Secrets(AppProperties props) {
        this.ownerToken = orGenerate(props.ownerToken(), "OWNER_TOKEN");
        this.viewerKey = orGenerate(props.viewerKey(), "VIEWER_KEY");
    }

    public boolean isOwner(String candidate) {
        return constantTimeEquals(ownerToken, candidate);
    }

    public boolean isViewer(String candidate) {
        return constantTimeEquals(viewerKey, candidate);
    }

    /** Only exposed through an owner-authenticated endpoint, so I can copy his link. */
    public String viewerKey() {
        return viewerKey;
    }

    private static String orGenerate(String value, String envName) {
        if (value != null && !value.isBlank()) {
            return value;
        }
        byte[] bytes = new byte[12];
        new SecureRandom().nextBytes(bytes);
        String generated = HexFormat.of().formatHex(bytes);
        log.warn("{} is not set — generated a temporary one for this run: {}", envName, generated);
        return generated;
    }

    /** Compares without leaking timing info about how many characters matched. */
    private static boolean constantTimeEquals(String expected, String candidate) {
        if (candidate == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8));
    }
}
