package com.dsu.plugin_catalog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReviewServiceTest {

    private PluginRepository pluginRepository;
    private ReviewRepository reviewRepository;
    private AppUserRepository userRepository;
    private ReviewService service;

    private final Plugin plugin = new Plugin("Bookmarks", "dev", null, PluginType.LAUNCHER,
            LocalDate.of(2026, 3, 14), false);
    private final AppUser mina = new AppUser("mina", "hash", "USER");
    private final LocalDateTime createdAt = LocalDateTime.of(2026, 10, 6, 10, 0);

    @BeforeEach
    void setUp() {
        pluginRepository = mock(PluginRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        userRepository = mock(AppUserRepository.class);
        service = new ReviewService(reviewRepository, pluginRepository, userRepository);
    }

    @Test
    void createRefusesMissingPlugin() {
        when(pluginRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.create(99L, "mina", 1, "short"));
        verify(reviewRepository, never()).existsByPluginIdAndOwnerUsername(any(), any());
    }

    @Test
    void createChecksRuleBAfterFindingPlugin() {
        when(pluginRepository.findById(1L)).thenReturn(Optional.of(plugin));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, "mina", 1, "too short"));

        assertEquals("a rating of 1 or 2 needs a comment of at least 20 characters", error.getMessage());
        verify(reviewRepository, never()).existsByPluginIdAndOwnerUsername(any(), any());
    }

    @Test
    void createChecksRuleBBeforeDeprecatedRuleA() {
        Plugin deprecated = new Plugin("Upbeat", "dev", null, PluginType.PANEL,
                LocalDate.of(2025, 9, 8), true);
        when(pluginRepository.findById(4L)).thenReturn(Optional.of(deprecated));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.create(4L, "mina", 1, "short"));

        assertEquals("a rating of 1 or 2 needs a comment of at least 20 characters", error.getMessage());
        verify(reviewRepository, never()).existsByPluginIdAndOwnerUsername(any(), any());
    }

    @Test
    void createRefusesDeprecatedPluginBeforeDuplicateCheck() {
        Plugin deprecated = new Plugin("Upbeat", "dev", null, PluginType.PANEL,
                LocalDate.of(2025, 9, 8), true);
        when(pluginRepository.findById(4L)).thenReturn(Optional.of(deprecated));

        ConflictException error = assertThrows(ConflictException.class,
                () -> service.create(4L, "mina", 8, "An acceptable comment."));

        assertEquals("plugin 4 is deprecated and no longer accepts reviews", error.getMessage());
        verify(reviewRepository, never()).existsByPluginIdAndOwnerUsername(any(), any());
    }

    @Test
    void createRefusesDuplicateReview() {
        when(pluginRepository.findById(1L)).thenReturn(Optional.of(plugin));
        when(reviewRepository.existsByPluginIdAndOwnerUsername(1L, "mina")).thenReturn(true);

        ConflictException error = assertThrows(ConflictException.class,
                () -> service.create(1L, "mina", 8, "A useful plugin for work."));

        assertEquals("you have already reviewed plugin 1", error.getMessage());
        verify(userRepository, never()).findByUsername(any());
    }

    @Test
    void createSavesWithTheLoggedInOwnerAndServerTime() {
        when(pluginRepository.findById(1L)).thenReturn(Optional.of(plugin));
        when(reviewRepository.existsByPluginIdAndOwnerUsername(1L, "mina")).thenReturn(false);
        when(userRepository.findByUsername("mina")).thenReturn(Optional.of(mina));
        when(reviewRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        Review saved = service.create(1L, "mina", 8, "A useful plugin for work.");

        assertSame(mina, saved.getOwner());
        assertSame(plugin, saved.getPlugin());
        assertEquals(8, saved.getRating());
        assertNotNull(saved.getCreatedAt());
        assertEquals("A useful plugin for work.", saved.getComment());
    }

    @Test
    void updateRefusesAnotherUsersReview() {
        Review review = new Review(plugin, mina, createdAt, 8, "A useful plugin for work.");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertThrows(ForbiddenException.class, () -> service.update(1L, "omar", 8, "Updated review."));
        assertEquals(8, review.getRating());
    }

    @Test
    void adminMayDeleteAnotherUsersReview() {
        Review review = new Review(plugin, mina, createdAt, 8, "A useful plugin for work.");
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(review));

        assertDoesNotThrow(() -> service.delete(1L, "admin", true));
        verify(reviewRepository).delete(review);
    }
}
