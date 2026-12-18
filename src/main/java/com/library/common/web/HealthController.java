package com.library.common.web;

import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Provides a lightweight health check endpoint to verify application startup and Java runtime.
 */
@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    @GetMapping
    public HealthResponse health() {
        return new HealthResponse(
                "UP",
                "library-management",
                System.getProperty("java.version"),
                Instant.now()
        );
    }

    public record HealthResponse(
            String status,
            String application,
            String javaVersion,
            Instant timestamp
    ) {
    }
}
