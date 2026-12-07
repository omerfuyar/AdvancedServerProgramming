package com.dsu.plugin_catalog;

// DTO for POST /api/auth/refresh and /api/auth/logout
public record RefreshTokenRequest(String refreshToken) {
}
