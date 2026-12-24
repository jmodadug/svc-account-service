package com.rideapp.account.model;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /v1/auth/refresh and /logout. */
public record RefreshTokenRequest(@NotBlank String refreshToken) {
}
