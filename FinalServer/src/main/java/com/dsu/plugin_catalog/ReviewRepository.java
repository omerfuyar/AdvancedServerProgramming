package com.dsu.plugin_catalog;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Implemented by Spring Data at startup, like PluginRepository.
public interface ReviewRepository extends JpaRepository<Review, Long> {

    // Review has no pluginId field: Spring reads "PluginId" as the path plugin.id.
    // SQL: where plugin_id = ? order by start_time  (sorting in SQL, not in Java)
    List<Review> findByPluginIdOrderByStartTime(Long pluginId);

    // select count(...) > 0 ... where plugin_id = ?  -> used by PluginService.delete for the 409
    boolean existsByPluginId(Long pluginId);

    // The overlap rule, written in JPQL (entity and field names, not table and column names).
    // Two bookings overlap when: new.start < old.end AND new.end > old.start.
    // Strict < and > mean touching bookings (11:00-12:00 right after 10:00-11:00) do NOT overlap.
    // :pluginId etc. are named parameters; @Param ties each one to a method argument.
    // Hibernate sends values separately from the SQL (the ? marks), which also prevents SQL injection.
    @Query("""
            select count(r) from Review r
            where r.plugin.id = :pluginId
              and r.startTime < :endTime
              and r.endTime > :startTime
            """)
    long countOverlapping(
            @Param("pluginId") Long pluginId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // Lab G: the same rule, without the review being moved, so it never overlaps itself.
    @Query("""
            select count(r) from Review r
            where r.plugin.id = :pluginId
              and r.id <> :id
              and r.startTime < :endTime
              and r.endTime > :startTime
            """)
    long countOverlappingExcept(
            @Param("pluginId") Long pluginId,
            @Param("id") Long id,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // GET /api/reviews/mine. "join fetch" loads plugin and owner in the same SQL:
    // one select instead of 1 + number of plugins (N+1).
    @Query("""
            select r from Review r
            join fetch r.plugin
            join fetch r.owner
            where r.owner.username = :username
            order by r.startTime
            """)
    List<Review> findMine(@Param("username") String username);
}
