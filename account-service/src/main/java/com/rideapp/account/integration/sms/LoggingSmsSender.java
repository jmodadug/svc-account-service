package com.rideapp.account.integration.sms;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Development stand-in: logs that a text would be sent, without the phone number
 * or the message (it holds the login code). Replace with a real SMS provider before launch.
 */
@Slf4j
@Component
public class LoggingSmsSender implements SmsSender {

    @Override
    public void send(String phoneE164, String message) {
        log.info("SMS not sent (no provider configured)");
    }
}
