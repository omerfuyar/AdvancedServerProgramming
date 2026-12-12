package com.dsu.plugin_catalog;

import java.time.LocalDate;

import jakarta.persistence.*;

@Entity
@Table(name = "plugin")
public class Plugin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "author", nullable = false, length = 100)
    private String author;

    @Column(name = "description", length = 300)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private PluginType type;

    @Column(name = "released_on", nullable = false)
    private LocalDate releasedOn;

    @Column(name = "deprecated", nullable = false)
    private boolean deprecated;

    protected Plugin() {
    }

    public Plugin(String name, String author, String description, PluginType type,
            LocalDate releasedOn, boolean deprecated) {
        this.name = name;
        this.author = author;
        this.description = description;
        this.type = type;
        this.releasedOn = releasedOn;
        this.deprecated = deprecated;
    }

    public void update(String name, String author, String description, PluginType type,
            LocalDate releasedOn, boolean deprecated) {
        this.name = name;
        this.author = author;
        this.description = description;
        this.type = type;
        this.releasedOn = releasedOn;
        this.deprecated = deprecated;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAuthor() {
        return author;
    }

    public String getDescription() {
        return description;
    }

    public PluginType getType() {
        return type;
    }

    public LocalDate getReleasedOn() {
        return releasedOn;
    }

    public boolean isDeprecated() {
        return deprecated;
    }
}
