package com.dsu.plugin_catalog;

import java.time.LocalDate;

public record PluginResponse(Long id, String name, String author, String description,
        PluginType type, LocalDate releasedOn, boolean deprecated) {

    public static PluginResponse from(Plugin plugin) {
        return new PluginResponse(plugin.getId(), plugin.getName(), plugin.getAuthor(),
                plugin.getDescription(), plugin.getType(), plugin.getReleasedOn(), plugin.isDeprecated());
    }
}
