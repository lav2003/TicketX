package com.ticketx.booking;

import com.ticketx.catalog.ShowSeat;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * One row per seat within a booking.
 */
@Entity
@Table(name = "booking_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BookingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "show_seat_id", nullable = false)
    private ShowSeat showSeat;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal priceAtBooking;   // snapshot — seat price may change later
}
