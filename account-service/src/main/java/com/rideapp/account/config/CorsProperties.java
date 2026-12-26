package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Websites allowed to call this service from a browser, under app.cors in application.yml
 * (the web versions of the rider app and the admin app). Phone apps don't need this: only browsers
 * enforce CORS. Other environments override the list with env vars, e.g. APP_CORS_ALLOWEDORIGINS_0.
 *
 * @param allowedOrigins exact origins such as http://localhost:8090 or https://admin.rideapp.com; empty = none
 */
@ConfigurationProperties("app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
