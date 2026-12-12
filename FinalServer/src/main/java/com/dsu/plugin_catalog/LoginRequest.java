package com.dsu.plugin_catalog;

import jakarta.validation.constraints.NotBlank;

// DTO for POST /api/auth/login
public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
