package com.esd.erp.dto;

// Answer of POST /api/auth/google: our own token (not Google's), used as "Authorization: Bearer ..."
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
