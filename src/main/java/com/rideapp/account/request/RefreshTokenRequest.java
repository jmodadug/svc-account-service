package com.rideapp.account.request;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/v1/auth/refresh and /logout. */
public record RefreshTokenRequest(@NotBlank String refreshToken) {
}
