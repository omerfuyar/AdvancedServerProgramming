package com.dsu.plugin_catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class PluginServiceTest {

    private final PluginRepository pluginRepository = mock(PluginRepository.class);
    private final ReviewRepository reviewRepository = mock(ReviewRepository.class);
    private final PluginService service = new PluginService(pluginRepository, reviewRepository);

    @Test
    void createRefusesDuplicateName() {
        when(pluginRepository.existsByName("Bookmarks")).thenReturn(true);

        ConflictException error = assertThrows(ConflictException.class,
                () -> service.create("Bookmarks", "dev", null, PluginType.LAUNCHER,
                        LocalDate.of(2026, 3, 14), false));

        assertEquals("plugin Bookmarks is taken", error.getMessage());
        verify(pluginRepository, never()).save(any());
    }

    @Test
    void updateRefusesNameUsedByAnotherPlugin() {
        Plugin existing = new Plugin("Clock", "dev", null, PluginType.WIDGET,
                LocalDate.of(2026, 3, 14), false);
        when(pluginRepository.findById(3L)).thenReturn(Optional.of(existing));
        when(pluginRepository.existsByNameAndIdNot("Bookmarks", 3L)).thenReturn(true);

        ConflictException error = assertThrows(ConflictException.class,
                () -> service.update(3L, "Bookmarks", "dev", null, PluginType.LAUNCHER,
                        LocalDate.of(2026, 3, 14), false));

        assertEquals("plugin Bookmarks is taken", error.getMessage());
        assertEquals("Clock", existing.getName());
    }
}
