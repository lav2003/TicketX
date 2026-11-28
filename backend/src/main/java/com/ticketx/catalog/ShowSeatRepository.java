package com.ticketx.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {
    List<ShowSeat> findByShowIdOrderBySeatLabel(Long showId);
    long countByShowIdAndStatus(Long showId, ShowSeat.SeatStatus status);
}
