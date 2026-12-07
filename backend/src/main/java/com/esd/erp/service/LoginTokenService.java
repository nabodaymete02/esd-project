package com.esd.erp.service;

import com.esd.erp.dto.TokenResponse;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

// Our own login token: subject and email are the Google e-mail, valid for one hour.
// The browser sends it back as a Bearer token on every API call.
@Service
public class LoginTokenService {

    private static final Duration VALIDITY = Duration.ofHours(1);

    private final JwtEncoder encoder;

    public LoginTokenService(JwtEncoder encoder) {
        this.encoder = encoder;
    }

    public TokenResponse issue(String email) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(email)
                .claim("email", email)
                .issuedAt(now)
                .expiresAt(now.plus(VALIDITY))
                .build();
        String token = encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", VALIDITY.toSeconds());
    }
}
