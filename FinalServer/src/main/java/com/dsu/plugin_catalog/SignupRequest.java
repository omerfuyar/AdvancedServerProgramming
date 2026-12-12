package com.dsu.plugin_catalog;

import jakarta.validation.constraints.NotBlank;

// DTO for POST /api/auth/signup. No role field: a client never chooses its own role.
public record SignupRequest(@NotBlank String username, @NotBlank String password) {
}
