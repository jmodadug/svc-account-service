package com.rideapp.account.request;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/v1/auth/otp/send. */
public record SendCodeRequest(@NotBlank String phone) {
}
