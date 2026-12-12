package com.dsu.plugin_catalog;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Plugins", description = "Study plugin catalogue")
@RestController
@RequestMapping("/api/plugins")
public class PluginController {

    private final PluginService pluginService;

    public PluginController(PluginService pluginService) {
        this.pluginService = pluginService;
    }

    @Operation(summary = "List plugins, optionally filtered by type")
    @ApiResponse(responseCode = "200", description = "All plugins or those matching the requested type")
    @ApiResponse(responseCode = "400", description = "Unknown plugin type")
    @GetMapping
    public List<PluginResponse> list(
            @RequestParam(required = false) PluginType type) {
        return pluginService.search(type).stream()
                .map(PluginResponse::from)
                .toList();
    }

    @Operation(summary = "Find one plugin by id")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @GetMapping("/{id}")
    public PluginResponse findOne(@PathVariable Long id) {
        return PluginResponse.from(pluginService.findById(id));
    }

    @Operation(summary = "Create a plugin")
    @ApiResponse(responseCode = "201", description = "Created, with a Location header")
    @ApiResponse(responseCode = "400", description = "Invalid plugin fields")
    @PostMapping
    public ResponseEntity<PluginResponse> create(@Valid @RequestBody PluginRequest request) {
        Plugin plugin = pluginService.create(request.name(), request.author(), request.description(),
                request.type(), request.releasedOn(), request.deprecated());
        return ResponseEntity.created(URI.create("/api/plugins/" + plugin.getId()))
                .body(PluginResponse.from(plugin));
    }

    @Operation(summary = "Update an existing plugin")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "400", description = "Invalid plugin fields")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @PutMapping("/{id}")
    public PluginResponse update(@PathVariable Long id, @Valid @RequestBody PluginRequest request) {
        return PluginResponse.from(pluginService.update(id, request.name(), request.author(), request.description(),
                request.type(), request.releasedOn(), request.deprecated()));
    }

    @Operation(summary = "Delete a plugin")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @ApiResponse(responseCode = "409", description = "Plugin has reviews")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        pluginService.delete(id);
        return ResponseEntity.noContent().build();
    }

}
