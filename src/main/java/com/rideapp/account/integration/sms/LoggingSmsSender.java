package com.rideapp.account.integration.sms;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Development stand-in: logs that a text would be sent, without the message body
 * (it holds the login code). Replace with a real SMS provider before launch.
 */
@Component
public class LoggingSmsSender implements SmsSender {
    private static final Logger log = LoggerFactory.getLogger(LoggingSmsSender.class);

    @Override
    public void send(String phoneE164, String message) {
        String masked = phoneE164.substring(0, phoneE164.length() - 4).replaceAll("\\d", "*")
                + phoneE164.substring(phoneE164.length() - 4);
        log.info("SMS not sent (no provider configured) to {}", masked);
    }
}
