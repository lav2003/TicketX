package com.ticketx.catalog;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "show_seats",
       uniqueConstraints = @UniqueConstraint(columnNames = {"show_id", "seat_label"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ShowSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;

    @Column(nullable = false, length = 10)
    private String seatLabel;    // "A1", "B12"

    @Column(length = 20)
    private String category;     // "RECLINER", "GOLD", "SILVER"

    @Column(precision = 10, scale = 2)
    private BigDecimal price;    // may differ from show base price

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private SeatStatus status;

    public enum SeatStatus { AVAILABLE, RESERVED, BOOKED }
}
