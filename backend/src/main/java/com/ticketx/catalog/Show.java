package com.ticketx.catalog;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "shows",
       uniqueConstraints = @UniqueConstraint(columnNames = {"venue_id", "show_time"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Show {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "show_time", nullable = false)
    private LocalDateTime showTime;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;    // ₹ per seat

    @Column(nullable = false)
    private Integer availableSeats;  // decremented on booking

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ShowStatus status;

    public enum ShowStatus { UPCOMING, ONGOING, COMPLETED, CANCELLED }
}
