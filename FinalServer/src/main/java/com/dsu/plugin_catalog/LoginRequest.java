package com.dsu.plugin_catalog;

// DTO for POST /api/auth/login
public record LoginRequest(String username, String password) {
}
