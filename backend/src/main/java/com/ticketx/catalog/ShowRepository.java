package com.ticketx.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowRepository extends JpaRepository<Show, Long> {

    /**
     * All UPCOMING shows for a movie in a city within a time window.
     */
    @Query("""
            SELECT s FROM Show s
            WHERE s.movie.id      = :movieId
              AND s.venue.city.id = :cityId
              AND s.showTime     >= :from
              AND s.showTime      < :to
              AND s.status        = 'UPCOMING'
            ORDER BY s.showTime
            """)
    List<Show> findShowsForMovieInCity(
            @Param("movieId") Long movieId,
            @Param("cityId")  Long cityId,
            @Param("from")    LocalDateTime from,
            @Param("to")      LocalDateTime to
    );

    boolean existsByVenueAndShowTime(Venue venue, LocalDateTime showTime);

    boolean existsByMovie_IdAndVenue_IdAndShowTimeAfterAndStatus(
            Long movieId, Long venueId, LocalDateTime after, Show.ShowStatus status);
}
