package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.model.request.RefreshTokenRequest;
import com.rideapp.account.model.request.SendCodeRequest;
import com.rideapp.account.model.request.VerifyCodeRequest;
import com.rideapp.account.model.response.CodeSentResponse;
import com.rideapp.account.model.response.LoginResponse;
import com.rideapp.account.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Open endpoints (no token needed) for logging in. */
@RestController
@RequestMapping(ApiPaths.AUTH)
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Step 1: text a 6-digit code to the phone. */
    @PostMapping(ApiPaths.OTP_SEND)
    public CodeSentResponse sendCode(@Valid @RequestBody SendCodeRequest request) {
        return authService.sendCode(request.phone());
    }

    /** Step 2: check the code; returns tokens (and creates the account on first login). */
    @PostMapping(ApiPaths.OTP_VERIFY)
    public LoginResponse verifyCode(@Valid @RequestBody VerifyCodeRequest request) {
        return authService.verifyCode(request.phone(), request.code());
    }

    /** Swap a refresh token for new tokens. Each refresh token works once. */
    @PostMapping(ApiPaths.REFRESH)
    public LoginResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping(ApiPaths.LOGOUT)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request.refreshToken());
    }
}
