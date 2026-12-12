package com.dsu.plugin_catalog;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

@Service
public class ReviewService {

    private static final String RULE_B_MESSAGE = "a rating of 1 or 2 needs a comment of at least 20 characters";

    private final ReviewRepository reviewRepository;
    private final PluginRepository pluginRepository;
    private final AppUserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository, PluginRepository pluginRepository,
            AppUserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.pluginRepository = pluginRepository;
        this.userRepository = userRepository;
    }

    public List<Review> findByPlugin(Long pluginId) {
        if (!pluginRepository.existsById(pluginId)) {
            throw new NotFoundException("Plugin " + pluginId + " not found");
        }
        return reviewRepository.findByPluginId(pluginId);
    }

    public List<Review> findMine(String username) {
        return reviewRepository.findMine(username);
    }

    public Review get(Long id, String username, boolean admin) {
        Review review = find(id);
        requireOwnerOrAdmin(review, username, admin);
        return review;
    }

    @Transactional
    public Review create(Long pluginId, String username, int rating, String comment) {
        Plugin plugin = pluginRepository.findById(pluginId)
                .orElseThrow(() -> new NotFoundException("Plugin " + pluginId + " not found"));
        checkRuleB(rating, comment);
        if (plugin.isDeprecated()) {
            throw new ConflictException("plugin " + pluginId + " is deprecated and no longer accepts reviews");
        }
        if (reviewRepository.existsByPluginIdAndOwnerUsername(pluginId, username)) {
            throw new ConflictException("you have already reviewed plugin " + pluginId);
        }
        AppUser owner = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User " + username + " not found"));
        return reviewRepository.save(new Review(plugin, owner, LocalDateTime.now(), rating, comment));
    }

    @Transactional
    public Review update(Long id, String username, int rating, String comment) {
        Review review = find(id);
        if (!review.isOwnedBy(username)) {
            throw new ForbiddenException("review " + id + " belongs to another user");
        }
        Plugin plugin = review.getPlugin();
        checkRuleB(rating, comment);
        if (plugin.isDeprecated()) {
            throw new ConflictException("plugin " + plugin.getId() + " is deprecated and no longer accepts reviews");
        }
        review.update(rating, comment);
        return review;
    }

    @Transactional
    public void delete(Long id, String username, boolean admin) {
        Review review = find(id);
        requireOwnerOrAdmin(review, username, admin);
        reviewRepository.delete(review);
    }

    private Review find(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Review " + id + " not found"));
    }

    private void requireOwnerOrAdmin(Review review, String username, boolean admin) {
        if (!admin && !review.isOwnedBy(username)) {
            throw new ForbiddenException("review " + review.getId() + " belongs to another user");
        }
    }

    private void checkRuleB(int rating, String comment) {
        if (rating <= 2 && (comment == null || comment.length() < 20)) {
            throw new IllegalArgumentException(RULE_B_MESSAGE);
        }
    }
}
