package com.rideapp.account.controller;

import com.rideapp.account.constants.ApiPaths;
import com.rideapp.account.model.SendCodeRequest;
import com.rideapp.account.model.VerifyCodeRequest;
import com.rideapp.account.model.CodeSentResponse;
import com.rideapp.account.model.LoginResponse;
import com.rideapp.account.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Logging in with a phone code. */
@RestController
@RequestMapping(path = ApiPaths.AUTH, produces = MediaType.APPLICATION_JSON_VALUE)
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Step 1: send a login code",
            description = "Texts a 6-digit code to the phone (US numbers). A new code can be asked for after 30 seconds.")
    @PostMapping(ApiPaths.OTP_SEND)
    public CodeSentResponse sendCode(@Valid @RequestBody SendCodeRequest request) {
        return authService.sendCode(request.phone());
    }

    @Operation(summary = "Step 2: check the code and log in",
            description = "Returns the user. Creates the account on first login (newUser = true: ask for the name next).")
    @PostMapping(ApiPaths.OTP_VERIFY)
    public LoginResponse verifyCode(@Valid @RequestBody VerifyCodeRequest request) {
        return authService.verifyCode(request.phone(), request.code());
    }
}
