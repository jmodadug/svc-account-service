package com.rideapp.account.model.response;

/** What the app shows after a code is sent. devCode is only set when app.otp.expose-code is on (dev). */
public record CodeSentResponse(String phone, long expiresInSeconds, long resendInSeconds, String devCode) {
}
