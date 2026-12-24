package com.rideapp.account.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.rideapp.auth.EnableRideAppSecurity;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;

/**
 * Token checking, open paths and roles come from lib-auth ({@link EnableRideAppSecurity});
 * open paths for this service are set in rideapp.auth.public-paths.
 * This service is the one that issues tokens, so it also signs them with the shared key.
 */
@Configuration
@EnableRideAppSecurity
public class SecurityConfig {

    @Bean
    JwtEncoder jwtEncoder(SecretKey rideAppJwtKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(rideAppJwtKey));
    }
}
