package com.rideapp.account.model;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /v1/auth/otp/verify. */
public record VerifyCodeRequest(@NotBlank String phone, @NotBlank String code) {
}
