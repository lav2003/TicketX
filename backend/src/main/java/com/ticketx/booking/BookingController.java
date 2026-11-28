package com.ticketx.booking;

import com.ticketx.booking.BookingDto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

/**
 * Booking flow — requires a valid JWT (any authenticated user).
 *
 * POST /api/v1/bookings/lock      — Step 1: lock seats for 10 min
 * POST /api/v1/bookings/confirm   — Step 2: convert lock into a booking
 * GET  /api/v1/bookings           — my booking history
 * GET  /api/v1/bookings/{id}      — single booking detail
 * POST /api/v1/bookings/{id}/cancel — cancel a confirmed booking
 */
@Tag(name = "Bookings", description = "Seat locking and booking management")
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService service;
    private final com.ticketx.repository.UserRepository userRepo;

    @PostMapping("/lock")
    @ResponseStatus(HttpStatus.OK)
    public LockResponse lock(
            @RequestBody @Valid LockSeatsRequest req,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.lockSeats(req, userId(principal));
    }

    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse confirm(
            @RequestBody @Valid ConfirmBookingRequest req,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.confirmBooking(req, userId(principal));
    }

    @GetMapping
    public List<BookingSummary> myBookings(
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.myBookings(userId(principal));
    }

    @GetMapping("/{id}")
    public BookingResponse getBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.getBooking(id, userId(principal));
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return service.cancelBooking(id, userId(principal));
    }

    // Resolve email → user ID
    private Long userId(UserDetails principal) {
        return userRepo.findByEmail(principal.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
    }
}
