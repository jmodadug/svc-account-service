package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.model.SendCodeRequest;
import com.rideapp.account.model.VerifyCodeRequest;
import com.rideapp.account.model.CodeSentResponse;
import com.rideapp.account.model.LoginResponse;
import com.rideapp.account.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Logging in with a phone code. */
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

    /** Step 2: check the code; returns the user (and creates the account on first login). */
    @PostMapping(ApiPaths.OTP_VERIFY)
    public LoginResponse verifyCode(@Valid @RequestBody VerifyCodeRequest request) {
        return authService.verifyCode(request.phone(), request.code());
    }
}
