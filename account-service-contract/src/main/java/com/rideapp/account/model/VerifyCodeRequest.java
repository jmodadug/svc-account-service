package com.rideapp.account.model;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /v1/auth/otp/verify. */
public record VerifyCodeRequest(@NotBlank String phone, @NotBlank String code) {

    /** Records print all fields by default; never print the login code into logs. */
    @Override
    public String toString() {
        return "VerifyCodeRequest[phone=" + phone + ", code=******]";
    }
}
