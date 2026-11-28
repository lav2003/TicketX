package com.ticketx.booking;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

/** All request/response DTOs for the booking API. */
public class BookingDto {

    // ── Requests ──────────────────────────────────────────────────────────────

    /** Step 1: user picks seats — we lock them in Redis for 10 minutes. */
    public record LockSeatsRequest(
            @NotNull  Long showId,
            @NotEmpty @Size(min = 1, max = 10) List<Long> seatIds
    ) {}

    /** Step 2: user confirms — we write the booking to the DB. */
    public record ConfirmBookingRequest(
            @NotNull String lockToken   // the token returned by the lock endpoint
    ) {}

    // ── Responses ─────────────────────────────────────────────────────────────

    public record LockResponse(
            String  lockToken,          // opaque key; pass back to /confirm
            Long    showId,
            List<String> seatLabels,
            BigDecimal totalAmount,
            int     expiresInSeconds    // 600 = 10 minutes
    ) {}

    public record BookingItemResponse(
            Long   seatId,
            String seatLabel,
            String category,
            BigDecimal price
    ) {}

    public record BookingResponse(
            Long   id,
            Long   showId,
            String movieTitle,
            String venueName,
            LocalDateTime showTime,
            List<BookingItemResponse> items,
            BigDecimal totalAmount,
            String status,
            Instant createdAt,
            Instant confirmedAt
    ) {}

    public record BookingSummary(
            Long   id,
            String movieTitle,
            String venueName,
            LocalDateTime showTime,
            int    seatCount,
            BigDecimal totalAmount,
            String status,
            Instant createdAt
    ) {}
}
