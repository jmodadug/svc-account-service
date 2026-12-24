package com.rideapp.account.model.response;

/** Tokens plus the user. newUser = true means the app should ask for the user's name next. */
public record LoginResponse(String accessToken, long expiresInSeconds, String refreshToken, boolean newUser,
                            UserResponse user) {
}
