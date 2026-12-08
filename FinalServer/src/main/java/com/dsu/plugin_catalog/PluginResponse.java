package com.dsu.plugin_catalog;

// What the API sends back for a plugin. Like ReviewResponse: the entity never leaves the server.
// Plugin has no lazy fields today, but returning it would still make every future column part of
// the API. This record changes only when we decide.
public record PluginResponse(Long id, String name, int capacity) {

    // Static factory: entity -> response. Used as PluginResponse::from in streams.
    public static PluginResponse from(Plugin plugin) {
        return new PluginResponse(plugin.getId(), plugin.getName(), plugin.getCapacity());
    }
}
