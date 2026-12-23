package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Settings under app.otp in application.yml. */
@ConfigurationProperties("app.otp")
public record OtpProperties(Duration ttl, Duration resendWait, int maxAttempts, boolean exposeCode, String pepper) {
}
