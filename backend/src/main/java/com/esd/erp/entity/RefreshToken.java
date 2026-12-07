package com.esd.erp.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

// One row per refresh token. A login creates a new "family"; every refresh replaces the token by a
// new one in the same family. The raw token is never stored, only its SHA-256 hash.
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "token_id")
    private Long id;

    @Column(name = "token_hash")
    private String tokenHash;

    private String email;

    @Column(name = "family_id")
    private UUID familyId;

    @Column(name = "family_started_at")
    private Instant familyStartedAt;

    @Column(name = "issued_at")
    private Instant issuedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    // set when the token was exchanged for a new one; presenting it again means it was copied
    @Column(name = "used_at")
    private Instant usedAt;

    // set on logout or when the family was shut down
    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected RefreshToken() {
    }

    public RefreshToken(String tokenHash, String email, UUID familyId, Instant familyStartedAt,
                        Instant issuedAt, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.email = email;
        this.familyId = familyId;
        this.familyStartedAt = familyStartedAt;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
    }

    public Long getId() { return id; }
    public String getTokenHash() { return tokenHash; }
    public String getEmail() { return email; }
    public UUID getFamilyId() { return familyId; }
    public Instant getFamilyStartedAt() { return familyStartedAt; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUsedAt() { return usedAt; }
    public Instant getRevokedAt() { return revokedAt; }

    public void markUsed(Instant when) { this.usedAt = when; }
}
