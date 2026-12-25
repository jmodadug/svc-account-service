package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Login-code settings under app.otp in application.yml.
 *
 * @param codeDigits      length of the code, e.g. 6
 * @param ttl             how long a code works
 * @param resendWait      wait before a new code may be sent to the same phone
 * @param maxAttempts     wrong tries allowed per code
 * @param maxCodesPerHour codes one phone may ask for in an hour
 * @param exposeCode      DEV ONLY: return the code in the API response
 * @param pepper          extra secret mixed into stored code hashes
 */
@ConfigurationProperties("app.otp")
public record OtpProperties(int codeDigits, Duration ttl, Duration resendWait, int maxAttempts, int maxCodesPerHour,
                            boolean exposeCode, String pepper) {
}
