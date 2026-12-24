package com.rideapp.account.service;

import com.rideapp.account.model.dto.TokenPair;
import com.rideapp.account.entity.RiderProfile;
import com.rideapp.account.entity.User;
import com.rideapp.account.enums.UserStatus;
import com.rideapp.account.exception.ApiException;
import com.rideapp.account.mapper.ResponseMapper;
import com.rideapp.account.repository.DriverProfileRepository;
import com.rideapp.account.repository.RiderProfileRepository;
import com.rideapp.account.repository.UserRepository;
import com.rideapp.account.model.response.CodeSentResponse;
import com.rideapp.account.model.response.LoginResponse;
import com.rideapp.account.model.response.UserResponse;
import com.rideapp.account.util.PhoneNumbers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Phone login. Same flow for new and returning users: send code → verify code → tokens.
 * New users are created on first verify; the app then asks for their name (newUser = true).
 */
@Service
public class AuthService {

    private final OtpService otpService;
    private final TokenService tokenService;
    private final UserRepository userRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final DriverProfileRepository driverProfileRepository;

    public AuthService(OtpService otpService, TokenService tokenService, UserRepository userRepository,
                       RiderProfileRepository riderProfileRepository,
                       DriverProfileRepository driverProfileRepository) {
        this.otpService = otpService;
        this.tokenService = tokenService;
        this.userRepository = userRepository;
        this.riderProfileRepository = riderProfileRepository;
        this.driverProfileRepository = driverProfileRepository;
    }

    public CodeSentResponse sendCode(String rawPhone) {
        return otpService.sendCode(PhoneNumbers.normalizeUs(rawPhone));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse verifyCode(String rawPhone, String code) {
        String phone = PhoneNumbers.normalizeUs(rawPhone);
        otpService.verifyCode(phone, code);

        User user = userRepository.findByPhone(phone).orElseGet(() -> {
            User created = userRepository.save(new User(phone));
            riderProfileRepository.save(new RiderProfile(created.getId()));
            return created;
        });
        ensureActive(user);
        return login(user);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResponse refresh(String refreshToken) {
        UUID userId = tokenService.consumeRefreshToken(refreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Please log in again"));
        ensureActive(user);
        return login(user);
    }

    public void logout(String refreshToken) {
        tokenService.revokeRefreshToken(refreshToken);
    }

    private LoginResponse login(User user) {
        TokenPair tokens = tokenService.issueTokens(user);
        UserResponse userResponse = ResponseMapper.toUserResponse(user,
                driverProfileRepository.findById(user.getId()).orElse(null));
        return new LoginResponse(tokens.accessToken(), tokens.expiresInSeconds(), tokens.refreshToken(),
                !user.isProfileComplete(), userResponse);
    }

    private static void ensureActive(User user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.forbidden("This account is not active. Please contact support.");
        }
    }
}
