package com.rideapp.account.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Open endpoints (no token needed) for logging in. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public record SendCodeRequest(@NotBlank String phone) {
    }

    public record VerifyCodeRequest(@NotBlank String phone, @NotBlank String code) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    /** Step 1: text a 6-digit code to the phone. */
    @PostMapping("/otp/send")
    public OtpService.CodeSent sendCode(@Valid @RequestBody SendCodeRequest body) {
        return auth.sendCode(body.phone());
    }

    /** Step 2: check the code; returns tokens (and creates the account on first login). */
    @PostMapping("/otp/verify")
    public AuthService.LoginResult verifyCode(@Valid @RequestBody VerifyCodeRequest body) {
        return auth.verifyCode(body.phone(), body.code());
    }

    /** Swap a refresh token for new tokens. Each refresh token works once. */
    @PostMapping("/refresh")
    public AuthService.LoginResult refresh(@Valid @RequestBody RefreshRequest body) {
        return auth.refresh(body.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest body) {
        auth.logout(body.refreshToken());
    }
}
