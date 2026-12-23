package com.rideapp.account.integration.sms;

/** Sends text messages. Swap LoggingSmsSender for a Twilio-backed one before launch. */
public interface SmsSender {
    void send(String phoneE164, String message);
}
