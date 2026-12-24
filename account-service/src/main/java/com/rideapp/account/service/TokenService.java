package com.rideapp.account.service;

import com.rideapp.account.config.JwtProperties;
import com.rideapp.auth.AuthClaims;
import com.rideapp.auth.RideAppAuthProperties;
import com.rideapp.account.constants.AppConstants;
import com.rideapp.account.model.TokenPair;
import com.rideapp.account.entity.RefreshToken;
import com.rideapp.account.entity.User;
import com.rideapp.account.exception.ApiException;
import com.rideapp.account.repository.RefreshTokenRepository;
import com.rideapp.account.util.Hashing;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Access tokens: short-lived JWTs (sub = user id, role = RIDER/DRIVER/ADMIN) that every
 * service can check with the shared key. Refresh tokens: random, stored as a hash,
 * rotated on each use; reusing an old one revokes all of that user's sessions.
 */
@Service
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;
    private final RideAppAuthProperties authProperties;
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    public TokenService(JwtEncoder jwtEncoder, JwtProperties jwtProperties, RideAppAuthProperties authProperties,
                        RefreshTokenRepository refreshTokenRepository, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.jwtProperties = jwtProperties;
        this.authProperties = authProperties;
        this.refreshTokenRepository = refreshTokenRepository;
        this.clock = clock;
    }

    @Transactional
    public TokenPair issueTokens(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(authProperties.issuer())
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(jwtProperties.accessTokenTtl()))
                .claim(AuthClaims.ROLE, user.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        String refreshToken = Hashing.randomToken(AppConstants.REFRESH_TOKEN_BYTES);
        refreshTokenRepository.save(new RefreshToken(user.getId(), Hashing.sha256Hex(refreshToken), now,
                now.plus(jwtProperties.refreshTokenTtl())));
        return new TokenPair(accessToken, jwtProperties.accessTokenTtl().toSeconds(), refreshToken);
    }

    /** Checks a refresh token and uses it up. Returns the user id it belongs to. */
    @Transactional(noRollbackFor = ApiException.class)
    public UUID consumeRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw ApiException.unauthorized("Please log in again");
        }
        RefreshToken token = refreshTokenRepository.findByTokenHash(Hashing.sha256Hex(rawToken))
                .orElseThrow(() -> ApiException.unauthorized("Please log in again"));
        if (token.isRevoked()) {
            // An old token came back: it may have been stolen. End every session for this user.
            refreshTokenRepository.revokeAllForUser(token.getUserId());
            throw ApiException.unauthorized("Please log in again");
        }
        if (!clock.instant().isBefore(token.getExpiresAt())) {
            throw ApiException.unauthorized("Your session has expired. Please log in again.");
        }
        token.revoke();
        refreshTokenRepository.save(token);
        return token.getUserId();
    }

    @Transactional
    public void revokeRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(Hashing.sha256Hex(rawToken)).ifPresent(token -> {
            token.revoke();
            refreshTokenRepository.save(token);
        });
    }
}
