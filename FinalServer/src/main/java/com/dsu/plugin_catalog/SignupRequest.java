package com.dsu.plugin_catalog;

// DTO for POST /api/auth/signup. No role field: a client never chooses its own role.
public record SignupRequest(String username, String password) {
}
