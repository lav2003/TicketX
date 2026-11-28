package com.ticketx.catalog;

/** Broadcast to WebSocket subscribers when a seat's status changes. */
public record SeatStatusEvent(
        Long   showId,
        Long   seatId,
        String status   // "AVAILABLE" | "LOCKED" | "BOOKED"
) {}
