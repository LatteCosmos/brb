package com.lattecosmos.brb.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Prints the two local URLs once the app is up, so a first run is copy-paste easy. */
@Component
public class StartupLinks {

    private static final Logger log = LoggerFactory.getLogger(StartupLinks.class);

    private final Secrets secrets;
    private final Environment env;

    public StartupLinks(Secrets secrets, Environment env) {
        this.secrets = secrets;
        this.env = env;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void printLinks() {
        String port = env.getProperty("local.server.port", "8080");
        log.info("""

                ===== brb is running =====
                  His page (share this): http://localhost:{}/?k={}
                  Your control page:     http://localhost:{}/me.html   (paste your owner token there)
                """, port, secrets.viewerKey(), port);
    }
}
