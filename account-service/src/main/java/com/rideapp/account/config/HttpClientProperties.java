package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Calls to other RideApp services, under app.http-client in application.yml.
 *
 * @param connectTimeout how long to wait for a connection
 * @param readTimeout    how long to wait for the answer
 * @param retry          retries for safe (GET) calls only
 */
@ConfigurationProperties("app.http-client")
public record HttpClientProperties(Duration connectTimeout, Duration readTimeout, Retry retry) {

    /**
     * @param maxAttempts total tries including the first, e.g. 3
     * @param backoff     wait before the first retry; doubles each time
     */
    public record Retry(int maxAttempts, Duration backoff) {
    }
}
