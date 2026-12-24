package com.rideapp.account.model.request;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/v1/auth/otp/verify. */
public record VerifyCodeRequest(@NotBlank String phone, @NotBlank String code) {
}
