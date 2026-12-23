package com.rideapp.account.auth;

import com.rideapp.account.common.ApiException;
import com.rideapp.account.common.PhoneNumbers;
import com.rideapp.account.driver.DriverProfileRepository;
import com.rideapp.account.me.UserView;
import com.rideapp.account.user.RiderProfile;
import com.rideapp.account.user.RiderProfileRepository;
import com.rideapp.account.user.User;
import com.rideapp.account.user.UserRepository;
import com.rideapp.account.user.UserStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Phone login. Same flow for new and returning users: send code → verify code → tokens.
 * New users are created on first verify; the app then asks for their name (newUser = true).
 */
@Service
public class AuthService {

    public record LoginResult(String accessToken, long expiresInSeconds, String refreshToken, boolean newUser,
                              UserView user) {
    }

    private final OtpService otp;
    private final TokenService tokens;
    private final UserRepository users;
    private final RiderProfileRepository riders;
    private final DriverProfileRepository drivers;

    public AuthService(OtpService otp, TokenService tokens, UserRepository users, RiderProfileRepository riders,
                       DriverProfileRepository drivers) {
        this.otp = otp;
        this.tokens = tokens;
        this.users = users;
        this.riders = riders;
        this.drivers = drivers;
    }

    public OtpService.CodeSent sendCode(String rawPhone) {
        return otp.send(PhoneNumbers.normalizeUs(rawPhone));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult verifyCode(String rawPhone, String code) {
        String phone = PhoneNumbers.normalizeUs(rawPhone);
        otp.verify(phone, code);

        User user = users.findByPhone(phone).orElseGet(() -> {
            User created = users.save(new User(phone));
            riders.save(new RiderProfile(created.getId()));
            return created;
        });
        ensureActive(user);
        return login(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult refresh(String refreshToken) {
        UUID userId = tokens.consumeRefreshToken(refreshToken);
        User user = users.findById(userId).orElseThrow(() -> ApiException.unauthorized("Please log in again"));
        ensureActive(user);
        return login(user);
    }

    public void logout(String refreshToken) {
        tokens.revoke(refreshToken);
    }

    private LoginResult login(User user) {
        TokenService.Tokens t = tokens.issue(user);
        UserView view = UserView.of(user, drivers.findById(user.getId()).orElse(null));
        return new LoginResult(t.accessToken(), t.expiresInSeconds(), t.refreshToken(), !user.isProfileComplete(),
                view);
    }

    private static void ensureActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.forbidden("This account is not active. Please contact support.");
        }
    }
}
