package com.dsu.plugin_catalog;

import java.time.LocalDateTime;

public record ReviewResponse(
        Long id,
        Long pluginId,
        String pluginName,
        String owner,
        LocalDateTime createdAt,
        int rating,
        String comment) {

    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getPlugin().getId(),
                review.getPlugin().getName(),
                review.getOwner().getUsername(),
                review.getCreatedAt(),
                review.getRating(),
                review.getComment());
    }
}
