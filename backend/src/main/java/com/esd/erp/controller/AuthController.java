package com.esd.erp.controller;

import com.esd.erp.dto.GoogleLoginRequest;
import com.esd.erp.dto.TokenResponse;
import com.esd.erp.dto.UserDto;
import com.esd.erp.exception.ApiException;
import com.esd.erp.service.GoogleTokenVerifier;
import com.esd.erp.service.LoginTokenService;
import com.esd.erp.service.RefreshTokenService;
import com.esd.erp.service.RefreshTokenService.Issued;
import com.esd.erp.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    // The refresh token travels only in this cookie: JavaScript cannot read it (HttpOnly), the browser
    // sends it only to /api/auth/* (Path) and only from our own site (SameSite=Strict).
    static final String REFRESH_COOKIE = "refresh_token";
    private static final String COOKIE_PATH = "/api/auth";

    private final UserService userService;
    private final GoogleTokenVerifier googleVerifier;
    private final LoginTokenService tokens;
    private final RefreshTokenService refreshTokens;
    private final boolean secureCookie;

    public AuthController(UserService userService, GoogleTokenVerifier googleVerifier, LoginTokenService tokens,
                          RefreshTokenService refreshTokens,
                          @Value("${app.refresh-cookie-secure:false}") boolean secureCookie) {
        this.userService = userService;
        this.googleVerifier = googleVerifier;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.secureCookie = secureCookie;
    }

    // After Google redirected back to React, React sends the one-time code here (no Authorization
    // header, nobody is logged in yet). We trade it for Google's ID token using the client secret.
    // If the token is valid and the e-mail is registered in the ERP, we answer with our own access token
    // (in the body) and a refresh token (in an HttpOnly cookie).
    // The role always comes from the database, never from Google's token.
    @PostMapping("/auth/google")
    public ResponseEntity<TokenResponse> loginWithGoogle(@Valid @RequestBody GoogleLoginRequest request) {
        String email = googleVerifier.verifiedEmail(
                googleVerifier.exchangeCode(request.code(), request.codeVerifier()));
        userService.getUser(email); // 403 when the e-mail is not registered
        Issued refresh = refreshTokens.start(email);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(refresh.rawToken(), refresh.maxAge()).toString())
                .body(tokens.issue(email));
    }

    // Called by the frontend when an API call answered 401 because the access token expired.
    // The refresh token comes from the cookie. It is single use: the answer carries a new access token
    // and a new cookie. Any failure also removes the cookie, so the browser stops sending a dead token.
    @PostMapping("/auth/refresh")
    public ResponseEntity<?> refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String rawToken) {
        try {
            Issued refresh = refreshTokens.rotate(rawToken);
            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie(refresh.rawToken(), refresh.maxAge()).toString())
                    .body(tokens.issue(refresh.email()));
        } catch (ApiException e) {
            return ResponseEntity.status(e.getStatus())
                    .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // Ends the login on the server: the refresh token family is revoked and the cookie removed.
    // The access token already issued stays valid until it expires (a few minutes), it is stateless.
    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String rawToken) {
        refreshTokens.revoke(rawToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .build();
    }

    @GetMapping("/me")
    public UserDto me(@AuthenticationPrincipal Jwt jwt) {
        return userService.getUser(jwt.getClaimAsString("email"));
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie) // true when served over HTTPS (production)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
