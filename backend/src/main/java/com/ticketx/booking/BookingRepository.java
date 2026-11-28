package com.ticketx.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("""
            SELECT b FROM Booking b
            JOIN FETCH b.items i
            JOIN FETCH i.showSeat s
            JOIN FETCH s.show sh
            JOIN FETCH sh.movie
            JOIN FETCH sh.venue v
            WHERE b.id = :id AND b.user.id = :userId
            """)
    Optional<Booking> findByIdAndUserId(
            @Param("id")     Long id,
            @Param("userId") Long userId
    );
}
