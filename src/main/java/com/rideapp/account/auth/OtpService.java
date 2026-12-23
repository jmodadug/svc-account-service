package com.rideapp.account.auth;

import com.rideapp.account.common.ApiException;
import com.rideapp.account.common.Hashing;
import com.rideapp.account.config.OtpProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Sends and checks 6-digit login codes. Limits: one new code per resend-wait,
 * at most {@value #MAX_CODES_PER_HOUR} codes per phone per hour, and
 * max-attempts wrong guesses per code.
 */
@Service
public class OtpService {
    static final int MAX_CODES_PER_HOUR = 5;
    static final int CODE_DIGITS = 6;

    /** What the app shows after a code is sent. devCode is only set when app.otp.expose-code is on. */
    public record CodeSent(String phone, long expiresInSeconds, long resendInSeconds, String devCode) {
    }

    private final OtpCodeRepository codes;
    private final SmsSender sms;
    private final OtpProperties props;
    private final Clock clock;

    public OtpService(OtpCodeRepository codes, SmsSender sms, OtpProperties props, Clock clock) {
        this.codes = codes;
        this.sms = sms;
        this.props = props;
        this.clock = clock;
    }

    @Transactional
    public CodeSent send(String phone) {
        Instant now = clock.instant();
        Optional<OtpCode> last = codes.findFirstByPhoneOrderByCreatedAtDesc(phone);
        if (last.isPresent()) {
            Instant canResendAt = last.get().getCreatedAt().plus(props.resendWait());
            if (now.isBefore(canResendAt)) {
                long wait = Duration.between(now, canResendAt).toSeconds() + 1;
                throw ApiException.tooManyRequests("Please wait " + wait + " seconds before asking for a new code");
            }
        }
        if (codes.countByPhoneAndCreatedAtAfter(phone, now.minus(Duration.ofHours(1))) >= MAX_CODES_PER_HOUR) {
            throw ApiException.tooManyRequests("Too many codes requested. Please try again in an hour.");
        }

        String code = Hashing.randomDigits(CODE_DIGITS);
        codes.save(new OtpCode(phone, hash(phone, code), props.maxAttempts(), now, now.plus(props.ttl())));
        sms.send(phone, "Your login code is " + code + ". It expires in " + props.ttl().toMinutes() + " minutes.");
        return new CodeSent(phone, props.ttl().toSeconds(), props.resendWait().toSeconds(),
                props.exposeCode() ? code : null);
    }

    /** Throws if the code is wrong, expired or used up; otherwise uses it up. */
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(String phone, String rawCode) {
        String code = rawCode == null ? "" : rawCode.replaceAll("\\s", "");
        Instant now = clock.instant();
        OtpCode otp = codes.findFirstByPhoneOrderByCreatedAtDesc(phone)
                .filter(c -> c.isUsable(now))
                .orElseThrow(() -> ApiException.badRequest("That code has expired. Ask for a new code."));

        if (!Hashing.matches(otp.getCodeHash(), hash(phone, code))) {
            otp.recordFailedAttempt();
            codes.save(otp);
            int left = otp.getAttemptsLeft();
            throw ApiException.badRequest(left <= 0
                    ? "Too many wrong tries. Ask for a new code."
                    : "That code isn't right. " + left + (left == 1 ? " try" : " tries") + " left.");
        }
        otp.consume();
        codes.save(otp);
    }

    private String hash(String phone, String code) {
        return Hashing.sha256Hex(props.pepper() + ":" + phone + ":" + code);
    }
}
