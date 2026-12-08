package com.dsu.plugin_catalog;

import java.time.LocalDateTime;

// DTO for POST /api/plugins/{pluginId}/reviews.
// Also the body of PUT /api/reviews/{id}.
// No id (the database assigns it), no pluginId (it comes from the URL path) and no owner
// (it comes from the login).
// Jackson parses ISO-8601 strings like "2026-10-14T10:00:00" into LocalDateTime;
// a badly formatted date is rejected with 400 before our code runs.
public record ReviewCreateRequest(
        LocalDateTime startTime,
        LocalDateTime endTime) {
}
