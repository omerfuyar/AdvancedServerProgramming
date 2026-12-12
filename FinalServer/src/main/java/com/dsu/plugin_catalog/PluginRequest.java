package com.dsu.plugin_catalog;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

// DTO for POST/PUT bodies: what a client is ALLOWED to send. No id field, so a client can't pick ids.
public record PluginRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 100) String author,
        @Size(max = 300) String description,
        @NotNull PluginType type,
        @NotNull @PastOrPresent LocalDate releasedOn,
        boolean deprecated) {
}
