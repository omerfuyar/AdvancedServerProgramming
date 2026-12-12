package com.dsu.plugin_catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record ReviewCreateRequest(
                @Min(1) @Max(10) int rating,
                @Size(max = 1000) String comment) {
}
