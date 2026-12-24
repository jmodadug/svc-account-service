package com.rideapp.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Token lifetimes under app.jwt in application.yml. The key and issuer are rideapp.auth.* (lib-auth). */
@ConfigurationProperties("app.jwt")
public record JwtProperties(Duration accessTokenTtl, Duration refreshTokenTtl) {
}
