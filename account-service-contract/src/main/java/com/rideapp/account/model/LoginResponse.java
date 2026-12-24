package com.rideapp.account.model;

/**
 * Result of a successful code check. newUser = true means the app should ask for the user's name next.
 * Tokens are added back when auth is integrated; until then the app sends user.id in the X-User-Id header.
 */
public record LoginResponse(boolean newUser, UserResponse user) {
}
