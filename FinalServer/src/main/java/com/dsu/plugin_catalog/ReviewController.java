package com.dsu.plugin_catalog;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

// HTTP layer only: maps URLs to service calls and service results to status codes.
// Errors are exceptions from ReviewService, answered by ApiExceptionHandler with an ApiError body.
// Every success returns ReviewResponse, never the Review entity.
// URL design: nested (/plugins/{pluginId}/reviews) when the plugin matters (list, create),
// flat (/reviews/{id}) when the review's own id is enough (read, move, cancel).
// Authentication is the caller, filled in by Spring Security: getName() is the Basic username
// or the token's sub claim. The server decides who is calling, never the request body.
@Tag(name = "Reviews", description = "Plugin reviews") // Swagger UI grouping
@RestController            // @Controller + @ResponseBody: return values become the JSON body
@RequestMapping("/api")    // prefix for every mapping in this class
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) { // injected by Spring
        this.reviewService = reviewService;
    }

    // GET /api/plugins/{pluginId}/reviews -> 200 with a list, or 404 for a missing plugin
    @Operation(summary = "List reviews for a plugin")
    @ApiResponse(responseCode = "200", description = "Reviews ordered by start time")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @GetMapping("/plugins/{pluginId}/reviews")
    public List<ReviewResponse> listForPlugin(@PathVariable Long pluginId) {
        // @PathVariable Long: Spring converts "1" -> 1L; "abc" -> 400 before this method runs
        return reviewService.findByPlugin(pluginId).stream() // missing plugin -> 404
                .map(ReviewResponse::from)
                .toList();
    }

    // POST /api/plugins/{pluginId}/reviews -> 201 / 400 / 404 / 409
    @Operation(summary = "Create a review for a plugin")
    @ApiResponse(responseCode = "201", description = "Created, with a Location header; the caller is the owner")
    @ApiResponse(responseCode = "400", description = "Invalid review request")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @ApiResponse(responseCode = "409", description = "Review overlaps an existing review")
    @PostMapping("/plugins/{pluginId}/reviews")
    public ResponseEntity<ReviewResponse> create(
            @PathVariable Long pluginId,
            @RequestBody ReviewCreateRequest request, // @RequestBody: JSON body -> record
            Authentication authentication) {
        // Unpack the DTO: the service gets plain values, never the request record.
        // 400 (bad times), 404 (no plugin), 409 (overlap) are thrown by the service.
        Review review = reviewService.create(
                pluginId, authentication.getName(), request.startTime(), request.endTime());
        // 201 Created + Location header telling the client where the new resource lives
        return ResponseEntity
                .created(URI.create("/api/reviews/" + review.getId()))
                .body(ReviewResponse.from(review));
    }

    // GET /api/reviews/mine -> 200 (an empty list is still 200). Replaces ?reservedBy=.
    // "mine" is never read as an {id}: a fixed path wins over a variable.
    @Operation(summary = "List the caller's reviews")
    @ApiResponse(responseCode = "200", description = "Reviews ordered by start time")
    @ApiResponse(responseCode = "401", description = "Login required")
    @GetMapping("/reviews/mine")
    public List<ReviewResponse> mine(Authentication authentication) {
        return reviewService.findMine(authentication.getName()).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    // GET /api/reviews/{id} -> 200 / 403 / 404 (owner or admin)
    @Operation(summary = "Find a review by id")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "403", description = "Not the owner and not an admin")
    @ApiResponse(responseCode = "404", description = "No such review")
    @GetMapping("/reviews/{id}")
    public ReviewResponse findOne(@PathVariable Long id, Authentication authentication) {
        return ReviewResponse.from(reviewService.get(
                id, authentication.getName(), isAdmin(authentication))); // missing -> 404
    }

    // PUT /api/reviews/{id} -> 200 / 400 / 403 / 404 / 409 (Lab G, owner only)
    @Operation(summary = "Move a review to a new time")
    @ApiResponse(responseCode = "200", description = "Moved")
    @ApiResponse(responseCode = "400", description = "Invalid times")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "No such review")
    @ApiResponse(responseCode = "409", description = "The new time overlaps another review")
    @PutMapping("/reviews/{id}")
    public ReviewResponse reschedule(@PathVariable Long id,
            @RequestBody ReviewCreateRequest request,
            Authentication authentication) {
        return ReviewResponse.from(reviewService.reschedule(
                id, authentication.getName(), request.startTime(), request.endTime()));
    }

    // DELETE /api/reviews/{id} -> 204 / 403 / 404 (owner or admin)
    @Operation(summary = "Delete a review")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "403", description = "Not the owner and not an admin")
    @ApiResponse(responseCode = "404", description = "No such review")
    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) { // Void = no body
        reviewService.delete(id, authentication.getName(), isAdmin(authentication)); // 404, 403
        return ResponseEntity.noContent().build();  // 204: done, nothing to send back
    }

    // Works for Basic and tokens: both give ROLE_ authorities
    private static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
