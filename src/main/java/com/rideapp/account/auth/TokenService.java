package com.rideapp.account.auth;

import com.rideapp.account.common.ApiException;
import com.rideapp.account.common.Hashing;
import com.rideapp.account.config.JwtProperties;
import com.rideapp.account.user.User;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Access tokens: short-lived JWTs (sub = user id, role = RIDER/DRIVER/ADMIN) that every
 * service can check with the shared key. Refresh tokens: random, stored as a hash,
 * rotated on each use; reusing an old one revokes all of that user's sessions.
 */
@Service
public class TokenService {

    public record Tokens(String accessToken, long expiresInSeconds, String refreshToken) {
    }

    private final JwtEncoder encoder;
    private final JwtProperties props;
    private final RefreshTokenRepository refreshTokens;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, JwtProperties props, RefreshTokenRepository refreshTokens, Clock clock) {
        this.encoder = encoder;
        this.props = props;
        this.refreshTokens = refreshTokens;
        this.clock = clock;
    }

    @Transactional
    public Tokens issue(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.issuer())
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(props.accessTokenTtl()))
                .claim("role", user.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String access = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        String refresh = Hashing.randomToken(32);
        refreshTokens.save(new RefreshToken(user.getId(), Hashing.sha256Hex(refresh), now,
                now.plus(props.refreshTokenTtl())));
        return new Tokens(access, props.accessTokenTtl().toSeconds(), refresh);
    }

    /** Checks a refresh token and uses it up. Returns the user id it belongs to. */
    @Transactional(noRollbackFor = ApiException.class)
    public java.util.UUID consumeRefreshToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw ApiException.unauthorized("Please log in again");
        }
        RefreshToken token = refreshTokens.findByTokenHash(Hashing.sha256Hex(rawToken))
                .orElseThrow(() -> ApiException.unauthorized("Please log in again"));
        if (token.isRevoked()) {
            // An old token came back: it may have been stolen. End every session for this user.
            refreshTokens.revokeAllForUser(token.getUserId());
            throw ApiException.unauthorized("Please log in again");
        }
        if (!clock.instant().isBefore(token.getExpiresAt())) {
            throw ApiException.unauthorized("Your session has expired. Please log in again.");
        }
        token.revoke();
        refreshTokens.save(token);
        return token.getUserId();
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokens.findByTokenHash(Hashing.sha256Hex(rawToken)).ifPresent(t -> {
            t.revoke();
            refreshTokens.save(t);
        });
    }
}
