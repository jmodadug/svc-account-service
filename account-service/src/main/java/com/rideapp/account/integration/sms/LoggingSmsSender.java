package com.rideapp.account.integration.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Development stand-in: logs that a text would be sent, without the message body
 * (it holds the login code). Replace with a real SMS provider before launch.
 */
@Slf4j
@Component
public class LoggingSmsSender implements SmsSender {

    @Override
    public void send(String phoneE164, String message) {
        String masked = phoneE164.substring(0, phoneE164.length() - 4).replaceAll("\\d", "*")
                + phoneE164.substring(phoneE164.length() - 4);
        log.info("SMS not sent (no provider configured) to {}", masked);
    }
}
