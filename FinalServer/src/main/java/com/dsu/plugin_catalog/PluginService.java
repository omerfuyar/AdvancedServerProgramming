package com.dsu.plugin_catalog;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;

import jakarta.transaction.Transactional;

@Service
public class PluginService {

    private final PluginRepository pluginRepository;
    private final ReviewRepository reviewRepository;

    public PluginService(PluginRepository pluginRepository, ReviewRepository reviewRepository) {
        this.pluginRepository = pluginRepository;
        this.reviewRepository = reviewRepository;
    }

    public List<Plugin> search(PluginType type) {
        return type == null ? pluginRepository.findAll() : pluginRepository.findByType(type);
    }

    public Plugin findById(Long id) {
        return pluginRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Plugin " + id + " not found"));
    }

    public Plugin create(String name, String author, String description, PluginType type,
            LocalDate releasedOn, boolean deprecated) {
        if (pluginRepository.existsByName(name)) {
            throw new ConflictException("plugin " + name + " is taken");
        }
        return pluginRepository.save(new Plugin(name, author, description, type, releasedOn, deprecated));
    }

    @Transactional
    public Plugin update(Long id, String name, String author, String description, PluginType type,
            LocalDate releasedOn, boolean deprecated) {
        Plugin plugin = findById(id);
        if (pluginRepository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("plugin " + name + " is taken");
        }
        plugin.update(name, author, description, type, releasedOn, deprecated);
        return plugin;
    }

    public void delete(Long id) {
        if (!pluginRepository.existsById(id)) {
            throw new NotFoundException("Plugin " + id + " not found");
        }
        if (reviewRepository.existsByPluginId(id)) {
            throw new ConflictException("Plugin " + id + " has reviews");
        }
        pluginRepository.deleteById(id);
    }
}
