package com.rideapp.account.model;

/** What the app shows after a code is sent. devCode is only set when app.otp.expose-code is on (dev). */
public record CodeSentResponse(String phone, long expiresInSeconds, long resendInSeconds, String devCode) {

    /** Never print the login code into logs. */
    @Override
    public String toString() {
        return "CodeSentResponse[phone=" + phone + ", expiresInSeconds=" + expiresInSeconds
                + ", resendInSeconds=" + resendInSeconds + ", devCode=" + (devCode == null ? null : "******") + "]";
    }
}
