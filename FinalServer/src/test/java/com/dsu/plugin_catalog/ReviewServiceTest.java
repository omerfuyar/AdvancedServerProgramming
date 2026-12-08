package com.dsu.plugin_catalog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// ReviewService alone: the repositories are Mockito fakes, no Spring and no database.
// A service throws; ApiExceptionHandler turns it into a status, so these tests check exceptions.
class ReviewServiceTest {

    private PluginRepository pluginRepository;
    private ReviewRepository reviewRepository;
    private AppUserRepository userRepository;
    private ReviewService service;

    private final Plugin plugin = new Plugin("Seminar A", 8);
    private final AppUser mina = new AppUser("mina", "hash", "USER");
    private final LocalDateTime ten = LocalDateTime.of(2026, 12, 1, 10, 0);
    private final LocalDateTime eleven = LocalDateTime.of(2026, 12, 1, 11, 0);

    @BeforeEach // runs before every test: fresh fakes each time
    void setUp() {
        pluginRepository = mock(PluginRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        userRepository = mock(AppUserRepository.class);
        service = new ReviewService(reviewRepository, pluginRepository, userRepository);
    }

    @Test
    void createRefusesEndBeforeStart() { // 400
        assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, "mina", eleven, ten));
        verify(reviewRepository, never()).save(any()); // and nothing was saved
    }

    @Test
    void createRefusesMissingPlugin() { // 404
        when(pluginRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.create(99L, "mina", ten, eleven));
    }

    @Test
    void createRefusesOverlap() { // 409
        when(pluginRepository.findById(1L)).thenReturn(Optional.of(plugin));
        when(reviewRepository.countOverlapping(eq(1L), any(), any())).thenReturn(1L);

        assertThrows(ConflictException.class, () -> service.create(1L, "mina", ten, eleven));
        verify(reviewRepository, never()).save(any());
    }

    @Test
    void deleteRefusesAnotherUser() { // 403, rule C
        Review minas = new Review(plugin, mina, ten, eleven);
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(minas));

        assertThrows(ForbiddenException.class, () -> service.delete(1L, "omar", false));
        verify(reviewRepository, never()).delete(any());
    }

    // ---------- Lab H1 ----------

    @Test
    void createSavesWithTheLoggedInOwner() {
        when(pluginRepository.findById(1L)).thenReturn(Optional.of(plugin));
        when(reviewRepository.countOverlapping(eq(1L), any(), any())).thenReturn(0L);
        when(userRepository.findByUsername("mina")).thenReturn(Optional.of(mina));
        when(reviewRepository.save(any())).thenAnswer(call -> call.getArgument(0));

        Review saved = service.create(1L, "mina", ten, eleven);

        assertSame(mina, saved.getOwner());
        assertSame(plugin, saved.getPlugin());
        assertEquals(ten, saved.getStartTime());
        assertEquals(eleven, saved.getEndTime());
    }

    @Test
    void ownerMayDelete() {
        Review minas = new Review(plugin, mina, ten, eleven);
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(minas));

        assertDoesNotThrow(() -> service.delete(1L, "mina", false));
        verify(reviewRepository).delete(minas);
    }

    @Test
    void adminMayDeleteAnotherUsersReview() {
        Review minas = new Review(plugin, mina, ten, eleven);
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(minas));

        assertDoesNotThrow(() -> service.delete(1L, "admin", true));
        verify(reviewRepository).delete(minas);
    }

    @Test
    void adminMayNotReschedule() { // Lab G: only the owner moves it
        Review minas = new Review(plugin, mina, ten, eleven);
        when(reviewRepository.findById(1L)).thenReturn(Optional.of(minas));

        assertThrows(ForbiddenException.class,
                () -> service.reschedule(1L, "admin", ten.plusHours(2), eleven.plusHours(2)));
        assertEquals(ten, minas.getStartTime()); // not moved
    }
}
