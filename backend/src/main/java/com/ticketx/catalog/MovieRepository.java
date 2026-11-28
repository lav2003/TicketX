
package com.ticketx.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    Optional<Movie> findByTitleIgnoreCase(String title);

    /**
     * Fetch the complete movie catalogue,
     * including movies without upcoming shows.
     */
    List<Movie> findAllByOrderByReleaseDateDesc();

    /**
     * Search movies that have upcoming shows,
     * optionally scoped to a city.
     */
    @Query("""
            SELECT DISTINCT m FROM Movie m
            JOIN Show s ON s.movie = m
            JOIN s.venue v
            WHERE s.status = 'UPCOMING'
              AND (:cityId IS NULL OR v.city.id = :cityId)
            ORDER BY m.releaseDate DESC
            """)
    List<Movie> search(@Param("cityId") Long cityId);
}
