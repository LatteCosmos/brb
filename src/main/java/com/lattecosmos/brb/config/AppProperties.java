package com.lattecosmos.brb.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the {@code app.*} block in application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String ownerToken,
        String viewerKey,
        int justFinishedMinutes,
        String displayName,
        String partnerName,
        String timezone,
        String publicUrl,
        String mailFrom,
        String mailFromName,
        String brevoApiKey
) {
}
