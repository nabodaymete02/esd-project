package com.esd.erp.dto;

import jakarta.validation.constraints.NotBlank;

// Body of POST /api/auth/google: the one-time code Google sent to the browser after the redirect,
// and the PKCE verifier that belongs to the login attempt
public record GoogleLoginRequest(
        @NotBlank(message = "Google code is missing") String code,
        @NotBlank(message = "Code verifier is missing") String codeVerifier) {
}
