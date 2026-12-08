package com.dsu.plugin_catalog;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Maps the existing review table (we map it, we don't change it; ddl-auto=validate checks it).
@Entity
@Table(name = "review")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // AUTO_INCREMENT
    private Long id;

    // The foreign key plugin_id becomes a reference to a Plugin object instead of a Long.
    // @ManyToOne: many reviews -> one plugin (read it from this class: "many of me, one of that").
    // fetch = LAZY: load the review now, the plugin only when someone calls a getter on it.
    //   Until then, `plugin` holds a Hibernate proxy that only knows the id.
    //   (The default for @ManyToOne is EAGER = an extra query every time, even if unused.)
    // optional = false: every review has a plugin (matches NOT NULL).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plugin_id") // the column that holds the foreign key
    private Plugin plugin;

    // Week 11: the owner is an account, taken from the login, never typed by the client.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    // No @Column needed: Spring Boot's naming rule maps camelCase -> snake_case
    private LocalDateTime startTime;    // start_time   DATETIME (date + time, no time zone)
    private LocalDateTime endTime;      // end_time     DATETIME

    // Deliberately one direction only: Plugin has no List<Review>.
    // That avoids endless JSON (plugin -> reviews -> plugin -> ...) and two sides to keep in sync.
    // "Reviews of plugin 1" is just a repository query (findByPluginId...).

    protected Review() {
    } // for Hibernate

    // No id parameter: a new review gets its id from the database on save().
    public Review(Plugin plugin, AppUser owner, LocalDateTime startTime, LocalDateTime endTime) {
        this.plugin = plugin;
        this.owner = owner;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public boolean isOwnedBy(String username) {
        return owner.getUsername().equals(username);
    }

    // Lab G: called on a managed review, so dirty checking writes the UPDATE at commit.
    public void reschedule(LocalDateTime startTime, LocalDateTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public Long getId() {
        return id;
    }

    public Plugin getPlugin() {
        return plugin;
    }

    public AppUser getOwner() {
        return owner;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }
}
