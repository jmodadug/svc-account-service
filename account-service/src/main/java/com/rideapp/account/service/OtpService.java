package com.rideapp.account.service;

import com.rideapp.account.config.OtpProperties;
import com.rideapp.account.constants.AppConstants;
import com.rideapp.account.entity.OtpCode;
import com.rideapp.account.exception.ApiException;
import com.rideapp.account.integration.sms.SmsSender;
import com.rideapp.account.repository.OtpCodeRepository;
import com.rideapp.account.model.CodeSentResponse;
import com.rideapp.account.util.Hashing;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Sends and checks 6-digit login codes. Limits: one new code per resend-wait,
 * at most OTP_MAX_CODES_PER_HOUR per phone, and max-attempts wrong guesses per code.
 */
@Service
public class OtpService {

    private final OtpCodeRepository otpCodeRepository;
    private final SmsSender smsSender;
    private final OtpProperties otpProperties;
    private final Clock clock;

    public OtpService(OtpCodeRepository otpCodeRepository, SmsSender smsSender, OtpProperties otpProperties,
                      Clock clock) {
        this.otpCodeRepository = otpCodeRepository;
        this.smsSender = smsSender;
        this.otpProperties = otpProperties;
        this.clock = clock;
    }

    public CodeSentResponse sendCode(String phone) {
        Instant now = clock.instant();
        Optional<OtpCode> last = otpCodeRepository.findFirstByPhoneOrderByCreatedAtDesc(phone);
        if (last.isPresent()) {
            Instant canResendAt = last.get().getCreatedAt().plus(otpProperties.resendWait());
            if (now.isBefore(canResendAt)) {
                long wait = Duration.between(now, canResendAt).toSeconds() + 1;
                throw ApiException.tooManyRequests("Please wait " + wait + " seconds before asking for a new code");
            }
        }
        long sentLastHour = otpCodeRepository.countByPhoneAndCreatedAtAfter(phone, now.minus(Duration.ofHours(1)));
        if (sentLastHour >= AppConstants.OTP_MAX_CODES_PER_HOUR) {
            throw ApiException.tooManyRequests("Too many codes requested. Please try again in an hour.");
        }

        String code = Hashing.randomDigits(AppConstants.OTP_CODE_DIGITS);
        otpCodeRepository.save(OtpCode.builder()
                .phone(phone)
                .codeHash(hash(phone, code))
                .attemptsLeft(otpProperties.maxAttempts())
                .createdAt(now)
                .expiresAt(now.plus(otpProperties.ttl()))
                .build());
        smsSender.send(phone, "Your login code is " + code + ". It expires in "
                + otpProperties.ttl().toMinutes() + " minutes.");
        return new CodeSentResponse(phone, otpProperties.ttl().toSeconds(), otpProperties.resendWait().toSeconds(),
                otpProperties.exposeCode() ? code : null);
    }

    /**
     * Throws if the code is wrong, expired or used up; otherwise uses it up.
     * Runs inside AuthService.verifyCode's transaction, which keeps a failed try even when it throws.
     */
    public void verifyCode(String phone, String rawCode) {
        String code = rawCode == null ? "" : rawCode.replaceAll("\\s", "");
        Instant now = clock.instant();
        OtpCode otp = otpCodeRepository.findFirstByPhoneOrderByCreatedAtDesc(phone)
                .filter(c -> c.isUsable(now))
                .orElseThrow(() -> ApiException.badRequest("That code has expired. Ask for a new code."));

        if (!Hashing.matches(otp.getCodeHash(), hash(phone, code))) {
            otp.recordFailedAttempt();
            otpCodeRepository.save(otp);
            int left = otp.getAttemptsLeft();
            throw ApiException.badRequest(left <= 0
                    ? "Too many wrong tries. Ask for a new code."
                    : "That code isn't right. " + left + (left == 1 ? " try" : " tries") + " left.");
        }
        otp.consume();
        otpCodeRepository.save(otp);
    }

    private String hash(String phone, String code) {
        return Hashing.sha256Hex(otpProperties.pepper() + ":" + phone + ":" + code);
    }
}
