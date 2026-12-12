package com.dsu.plugin_catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// Implemented by Spring Data at startup, like PluginRepository.
public interface ReviewRepository extends JpaRepository<Review, Long> {

        // Load both lazy relations with each review to avoid one query per row in the
        // response.
        @Query("""
                        select r from Review r
                        join fetch r.plugin
                        join fetch r.owner
                        where r.plugin.id = :pluginId
                        order by r.createdAt
                        """)
        List<Review> findByPluginId(@Param("pluginId") Long pluginId);

        // select count(...) > 0 ... where plugin_id = ? -> used by PluginService.delete
        // for the 409
        boolean existsByPluginId(Long pluginId);

        boolean existsByPluginIdAndOwnerUsername(Long pluginId, String username);

        // GET /api/reviews/mine. "join fetch" loads plugin and owner in the same SQL:
        // one select instead of 1 + number of plugins (N+1).
        @Query("""
                        select r from Review r
                        join fetch r.plugin
                        join fetch r.owner
                        where r.owner.username = :username
                        order by r.createdAt
                        """)
        List<Review> findMine(@Param("username") String username);
}
