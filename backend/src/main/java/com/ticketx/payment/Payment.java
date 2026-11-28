package com.ticketx.payment;

import com.ticketx.booking.Booking;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Tracks a Razorpay payment attempt for a booking.
 *
 * Lifecycle:
 *   CREATED  → Razorpay order created, waiting for user to pay
 *   SUCCESS  → webhook confirmed payment
 *   FAILED   → webhook reported failure
 *   REFUNDED → future: refund processed
 */
@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    /** Razorpay order ID — e.g. order_ABC123 */
    @Column(length = 100, unique = true)
    private String razorpayOrderId;

    /** Razorpay payment ID — set after success webhook */
    @Column(length = 100)
    private String razorpayPaymentId;

    /** Razorpay signature — set after success webhook (kept for audit) */
    @Column(length = 300)
    private String razorpaySignature;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;      // in INR

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private PaymentStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); updatedAt = createdAt; }

    @PreUpdate
    void preUpdate() { updatedAt = Instant.now(); }

    public enum PaymentStatus { CREATED, SUCCESS, FAILED, REFUNDED }
}
