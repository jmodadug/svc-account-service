package com.rideapp.account.model;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /v1/auth/otp/send. */
public record SendCodeRequest(@NotBlank String phone) {
}
