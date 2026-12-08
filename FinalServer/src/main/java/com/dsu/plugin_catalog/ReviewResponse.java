package com.dsu.plugin_catalog;

import java.time.LocalDateTime;

// What the API sends back for a review. We never return the Review entity itself:
//  - its plugin field is a LAZY Hibernate proxy, and serializing it can fail (hibernateLazyInitializer)
//  - every entity field would become part of the API
//  - this record is OUR contract; it changes only when we decide, not when the table does
public record ReviewResponse(
        Long id,
        Long pluginId,
        String pluginName,
        String owner,
        LocalDateTime startTime,
        LocalDateTime endTime) {

    // Static factory: entity -> response. Used as ReviewResponse::from in streams.
    public static ReviewResponse from(Review review) {
        return new ReviewResponse(
                review.getId(),
                review.getPlugin().getId(),   // proxy already knows its id: no SQL
                review.getPlugin().getName(), // first real access to the proxy: SELECT from plugin
                                                 // (unless join fetch already loaded it)
                review.getOwner().getUsername(), // the username, never the AppUser entity
                review.getStartTime(),
                review.getEndTime());
    }
}
