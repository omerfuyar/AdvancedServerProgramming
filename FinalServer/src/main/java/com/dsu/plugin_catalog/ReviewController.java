package com.dsu.plugin_catalog;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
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

@Tag(name = "Reviews", description = "Plugin reviews")
@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @Operation(summary = "List reviews for a plugin")
    @ApiResponse(responseCode = "200", description = "Reviews ordered by creation time")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @GetMapping("/plugins/{pluginId}/reviews")
    public List<ReviewResponse> listForPlugin(@PathVariable Long pluginId) {
        return reviewService.findByPlugin(pluginId).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Operation(summary = "Create a review for a plugin")
    @ApiResponse(responseCode = "201", description = "Created, with a Location header; the caller is the owner")
    @ApiResponse(responseCode = "400", description = "Invalid review request")
    @ApiResponse(responseCode = "404", description = "No such plugin")
    @ApiResponse(responseCode = "409", description = "Deprecated plugin or duplicate review")
    @PostMapping("/plugins/{pluginId}/reviews")
    public ResponseEntity<ReviewResponse> create(
            @PathVariable Long pluginId,
            @Valid @RequestBody ReviewCreateRequest request,
            Authentication authentication) {
        Review review = reviewService.create(
                pluginId, authentication.getName(), request.rating(), request.comment());
        return ResponseEntity
                .created(URI.create("/api/reviews/" + review.getId()))
                .body(ReviewResponse.from(review));
    }

    @Operation(summary = "List the caller's reviews")
    @ApiResponse(responseCode = "200", description = "Reviews ordered by creation time")
    @ApiResponse(responseCode = "401", description = "Login required")
    @GetMapping("/reviews/mine")
    public List<ReviewResponse> mine(Authentication authentication) {
        return reviewService.findMine(authentication.getName()).stream()
                .map(ReviewResponse::from)
                .toList();
    }

    @Operation(summary = "Find a review by id")
    @ApiResponse(responseCode = "200", description = "Found")
    @ApiResponse(responseCode = "403", description = "Not the owner and not an admin")
    @ApiResponse(responseCode = "404", description = "No such review")
    @GetMapping("/reviews/{id}")
    public ReviewResponse findOne(@PathVariable Long id, Authentication authentication) {
        return ReviewResponse.from(reviewService.get(
                id, authentication.getName(), isAdmin(authentication)));
    }

    @Operation(summary = "Update a review")
    @ApiResponse(responseCode = "200", description = "Updated")
    @ApiResponse(responseCode = "400", description = "Invalid review request or Rule B")
    @ApiResponse(responseCode = "403", description = "Not the owner")
    @ApiResponse(responseCode = "404", description = "No such review")
    @ApiResponse(responseCode = "409", description = "The plugin is deprecated")
    @PutMapping("/reviews/{id}")
    public ReviewResponse update(@PathVariable Long id,
            @Valid @RequestBody ReviewCreateRequest request,
            Authentication authentication) {
        return ReviewResponse.from(reviewService.update(
                id, authentication.getName(), request.rating(), request.comment()));
    }

    @Operation(summary = "Delete a review")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "403", description = "Not the owner and not an admin")
    @ApiResponse(responseCode = "404", description = "No such review")
    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        reviewService.delete(id, authentication.getName(), isAdmin(authentication));
        return ResponseEntity.noContent().build();
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}
