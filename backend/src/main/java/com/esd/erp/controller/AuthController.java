package com.esd.erp.controller;

import com.esd.erp.dto.GoogleLoginRequest;
import com.esd.erp.dto.TokenResponse;
import com.esd.erp.dto.UserDto;
import com.esd.erp.service.GoogleTokenVerifier;
import com.esd.erp.service.LoginTokenService;
import com.esd.erp.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final UserService userService;
    private final GoogleTokenVerifier googleVerifier;
    private final LoginTokenService tokens;

    public AuthController(UserService userService, GoogleTokenVerifier googleVerifier, LoginTokenService tokens) {
        this.userService = userService;
        this.googleVerifier = googleVerifier;
        this.tokens = tokens;
    }

    // After Google redirected back to React, React sends the one-time code here (no Authorization
    // header, nobody is logged in yet). We trade it for Google's ID token using the client secret.
    // If the token is valid and the e-mail is registered in the ERP, we answer with our own token.
    // The role always comes from the database, never from Google's token.
    @PostMapping("/auth/google")
    public TokenResponse loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
        String email = googleVerifier.verifiedEmail(
                googleVerifier.exchangeCode(request.code(), request.codeVerifier()));
        userService.getUser(email); // 403 when the e-mail is not registered
        return tokens.issue(email);
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getUser(jwt.getClaimAsString("email"));
    }
}
