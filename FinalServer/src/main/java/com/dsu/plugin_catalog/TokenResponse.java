package com.dsu.plugin_catalog;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
