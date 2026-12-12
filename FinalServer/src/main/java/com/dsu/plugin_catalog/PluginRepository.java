package com.dsu.plugin_catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

// No class implements this interface: Spring Data generates the implementation at startup.
// JpaRepository<Plugin, Long> = entity type + id type, and gives findAll, findById, save,
// deleteById, existsById, count for free.
public interface PluginRepository
                extends JpaRepository<Plugin, Long> {

        List<Plugin> findByType(PluginType type);

        boolean existsByName(String name);

        boolean existsByNameAndIdNot(String name, Long id);
}
