package com.dsu.plugin_catalog;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

// HTTP layer for plugins: paths, request bodies, status codes, headers. No rules, no SQL.
// No try/catch either: errors are exceptions from PluginService, turned into ApiError bodies by
// ApiExceptionHandler. Every success returns PluginResponse, never the Plugin entity.
// The @Operation/@ApiResponse annotations only feed springdoc (Swagger UI at /swagger-ui.html).
@Tag(name = "Plugins", description = "Study plugin catalogue")
@RestController              // return values are written as JSON by Jackson
@RequestMapping("/api/plugins") // prefix: method mappings add to it, they don't repeat it
public class PluginController {

    private final PluginService pluginService;

    public PluginController(PluginService pluginService) { // the single shared PluginService bean
        this.pluginService = pluginService;
    }

    // GET /api/plugins?minCapacity=&keyword=  -> one endpoint, optional filters (not /plugins/search)
    @Operation(summary = "List plugins, optionally filtered by minimum capacity and by keyword")
    @ApiResponse(responseCode = "200", description = "The plugins that match every filter given")
    @ApiResponse(responseCode = "400", description = "minCapacity is not a number")
    @GetMapping
    public List<PluginResponse> list(
            // required = false: absent -> null. "abc" can't become Integer -> 400 from ApiExceptionHandler
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) String keyword) {
        return pluginService.search(minCapacity, keyword).stream()
                .map(PluginResponse::from)
                .toList();
    }

    // GET /api/plugins/{id} -> 200 or 404
    @Operation(summary = "Find one plugin by id")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @GetMapping("/{id}")
    public PluginResponse findOne(@PathVariable Long id) {
        return PluginResponse.from(pluginService.findById(id)); // missing -> NotFoundException -> 404
    }

    // POST /api/plugins -> 201 + Location, or 400
    @Operation(summary = "Create a plugin")
    @ApiResponse(responseCode = "201", description = "Created, with a Location header")
    @ApiResponse(responseCode = "400", description = "Name missing or capacity is not between 1 and 20")
    @PostMapping
    public ResponseEntity<PluginResponse> create(@RequestBody PluginRequest request) { // without @RequestBody: all nulls/0
        Plugin plugin = pluginService.create(request.name(), request.capacity());
        // created() sets status 201 AND the Location header together
        return ResponseEntity.created(URI.create("/api/plugins/" + plugin.getId())).body(PluginResponse.from(plugin));
    }

    // PUT /api/plugins/{id} -> 200 / 400 / 404. Idempotent: sending it twice leaves the same state.
    @Operation(summary = "Update an existing plugin")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "400", description = "Name missing or capacity is not between 1 and 20")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @PutMapping("/{id}")
    public PluginResponse update(@PathVariable Long id, @RequestBody PluginRequest request) {
        return PluginResponse.from(pluginService.update(id, request.name(), request.capacity()));
    }

    // DELETE /api/plugins/{id} -> 204 / 404 / 409
    @Operation(summary = "Delete a plugin")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @ApiResponse(responseCode = "409", description = "Plugin has reviews")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        pluginService.delete(id);
        return ResponseEntity.noContent().build(); // 204: success, no body
    }

    // GET /api/plugins/stats -> {"plugins": 3}. Jackson writes a Map as a JSON object.
    // "/stats" is not taken as an {id}: Spring prefers the literal path over the pattern.
    @Operation(summary = "Count plugins")
    @ApiResponse(responseCode = "200", description = "Plugin count")
    @GetMapping("/stats")
    public Map<String, Long> stats() {
        return Map.of("plugins", pluginService.count());
    }
}
