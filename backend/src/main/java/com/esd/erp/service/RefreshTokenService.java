package com.esd.erp.service;

import com.esd.erp.entity.RefreshToken;
import com.esd.erp.exception.ApiException;
import com.esd.erp.repository.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

// Long-lived refresh tokens: a login gets one, and it can be traded (once) for a new access token.
//  - the token is a random string; only its SHA-256 hash is stored
//  - rotation: every refresh returns a NEW refresh token and marks the old one as used
//  - reuse detection: a used token presented again means it was copied, so the whole family is revoked
//  - the family has an absolute lifetime, so a session cannot be kept alive forever by refreshing
@Service
public class RefreshTokenService {

    public static final String EXPIRED = "Session expired, please sign in again";

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    // what the controller needs to build the cookie and the new access token
    public record Issued(String email, String rawToken, Duration maxAge) {
    }

    private final RefreshTokenRepository repository;
    private final UserService userService;
    private final Duration tokenLifetime;
    private final Duration familyLifetime;

    public RefreshTokenService(RefreshTokenRepository repository, UserService userService,
                               @Value("${app.refresh-token-days:7}") long tokenDays,
                               @Value("${app.refresh-family-max-days:30}") long familyDays) {
        this.repository = repository;
        this.userService = userService;
        this.tokenLifetime = Duration.ofDays(tokenDays);
        this.familyLifetime = Duration.ofDays(familyDays);
    }

    // Called after a successful Google login: starts a new family.
    @Transactional
    public Issued start(String email) {
        Instant now = Instant.now();
        repository.deleteExpiredBefore(now.minus(Duration.ofDays(1))); // housekeeping, keeps the table small
        return save(email, UUID.randomUUID(), now, now);
    }

    // Called by POST /api/auth/refresh. noRollbackFor: when we reject a reused token we first revoke
    // the family and then throw; a normal rollback would undo that revocation.
    @Transactional(noRollbackFor = ApiException.class)
    public Issued rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, EXPIRED);
        }
        Instant now = Instant.now();
        RefreshToken token = repository.findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, EXPIRED));

        if (token.getRevokedAt() != null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, EXPIRED);
        }
        if (token.getUsedAt() != null) {
            repository.revokeFamily(token.getFamilyId(), now);
            log.warn("Refresh token reuse detected for {}, session family revoked", token.getEmail());
            throw new ApiException(HttpStatus.UNAUTHORIZED, EXPIRED);
        }
        if (token.getExpiresAt().isBefore(now)
                || token.getFamilyStartedAt().plus(familyLifetime).isBefore(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, EXPIRED);
        }
        // the user may have been removed or changed since the login
        if (userService.findRole(token.getEmail()).isEmpty()) {
            repository.revokeFamily(token.getFamilyId(), now);
            throw new ApiException(HttpStatus.FORBIDDEN, UserService.INVALID_LOGIN);
        }

        token.markUsed(now);
        return save(token.getEmail(), token.getFamilyId(), token.getFamilyStartedAt(), now);
    }

    // Called by POST /api/auth/logout. Always succeeds, an unknown token is simply ignored.
    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        repository.findByTokenHashForUpdate(hash(rawToken))
                .ifPresent(t -> repository.revokeFamily(t.getFamilyId(), Instant.now()));
    }

    private Issued save(String email, UUID family, Instant familyStarted, Instant now) {
        String raw = newRawToken();
        // never live past the absolute end of the family
        Instant expires = now.plus(tokenLifetime);
        Instant familyEnd = familyStarted.plus(familyLifetime);
        if (expires.isAfter(familyEnd)) {
            expires = familyEnd;
        }
        repository.save(new RefreshToken(hash(raw), email, family, familyStarted, now, expires));
        return new Issued(email, raw, Duration.between(now, expires));
    }

    private static String newRawToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
