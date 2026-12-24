package com.rideapp.account.model.dto;

/** Tokens issued at login or refresh, passed from TokenService to AuthService. */
public record TokenPair(String accessToken, long expiresInSeconds, String refreshToken) {
}
