package com.esd.erp.service;

import com.esd.erp.dto.TokenResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

// Our own access token: subject and email are the Google e-mail, short lived (15 minutes by default).
// The browser sends it back as a Bearer token on every API call. When it expires the browser gets
// a new one with its refresh token (see RefreshTokenService).
@Service
public class LoginTokenService {

    private final Duration validity;
    private final JwtEncoder encoder;

    public LoginTokenService(JwtEncoder encoder, @Value("${app.access-token-minutes:15}") long minutes) {
        this.encoder = encoder;
        this.validity = Duration.ofMinutes(minutes);
    }

    public TokenResponse issue(String email) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(email)
                .claim("email", email)
                .issuedAt(now)
                .expiresAt(now.plus(validity))
                .build();
        String token = encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", validity.toSeconds());
    }
}
