package com.lattecosmos.brb.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tiny public endpoint for the hosting platform's health check and the keep-awake ping.
 * It never touches the database, so pinging it is cheap.
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public String health() {
        return "ok";
    }
}
