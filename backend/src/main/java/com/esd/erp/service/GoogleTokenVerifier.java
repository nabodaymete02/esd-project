package com.esd.erp.service;

import com.esd.erp.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.util.List;

// Checks the Google ID token that the browser sends us: signature (Google's public keys),
// issuer, audience (our client id), expiry and a verified e-mail.
// The Google token is used once and then thrown away, we issue our own token after it.
@Component
public class GoogleTokenVerifier {

    private static final String GOOGLE_KEYS = "https://www.googleapis.com/oauth2/v3/certs";
    // Google uses both spellings of the issuer
    private static final List<String> ISSUERS = List.of("https://accounts.google.com", "accounts.google.com");
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GoogleTokenVerifier.class);
    private static final String GENERIC_FAILURE = "Invalid Google token";

    // a private field, not a @Bean, so it does not clash with the decoder for our own tokens
    private final JwtDecoder googleDecoder;

    private static final String TOKEN_URL = "https://oauth2.googleapis.com/token";

    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;
    private final RestClient http = RestClient.create();

    public GoogleTokenVerifier(@Value("${app.google-client-id}") String clientId,
                               @Value("${app.google-client-secret}") String clientSecret,
                               @Value("${app.google-redirect-uri}") String redirectUri) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_KEYS).build();

        OAuth2TokenValidator<Jwt> issuer = jwt -> ISSUERS.contains(jwt.getClaimAsString("iss"))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "wrong issuer", null));

        OAuth2TokenValidator<Jwt> audience = jwt -> jwt.getAudience() != null && jwt.getAudience().contains(clientId)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "wrong audience", null));

        // setJwtValidator replaces the default checks, so the expiry check is added back here
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(), issuer, audience));
        this.googleDecoder = decoder;
    }

    // Authorization code flow, step 2: trade the one-time code (plus the PKCE verifier) for the ID token.
    // Google checks the client secret and that the redirect uri is the one used in step 1.
    public String exchangeCode(String code, String codeVerifier) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("code_verifier", codeVerifier);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("redirect_uri", redirectUri);
        try {
            GoogleTokens tokens = http.post().uri(TOKEN_URL)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(GoogleTokens.class);
            if (tokens == null || tokens.id_token() == null) {
                throw new IllegalStateException("no id_token in Google's answer");
            }
            return tokens.id_token();
        } catch (RuntimeException e) {
            log.warn("Google code exchange failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.UNAUTHORIZED, GENERIC_FAILURE);
        }
    }

    // only the field we need from Google's token answer
    private record GoogleTokens(String id_token) {
    }

    // Returns the verified e-mail. Any problem is a 401 without saying which check failed.
    public String verifiedEmail(String idToken) {
        Jwt jwt;
        try {
            jwt = googleDecoder.decode(idToken);
        } catch (RuntimeException e) {
            // the real reason goes to the server log only, the browser just gets the generic message
            log.warn("Google token rejected: {}", e.getMessage(), e);
            throw new ApiException(HttpStatus.UNAUTHORIZED, GENERIC_FAILURE);
        }
        String email = jwt.getClaimAsString("email");
        if (email == null || !Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) {
            log.warn("Google token has no verified e-mail");
            throw new ApiException(HttpStatus.UNAUTHORIZED, GENERIC_FAILURE);
        }
        return email;
    }
}
