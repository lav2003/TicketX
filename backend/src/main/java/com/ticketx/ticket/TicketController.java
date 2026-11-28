package com.ticketx.ticket;

import com.ticketx.booking.Booking;
import com.ticketx.booking.BookingRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import com.ticketx.repository.UserRepository;

import java.io.IOException;

/**
 * GET /api/v1/tickets/{bookingId}      → download PDF ticket
 * GET /api/v1/tickets/{bookingId}/qr   → download QR PNG only
 *
 * Both require JWT. User can only download their own ticket.
 */
@Tag(name = "Tickets", description = "Download PDF e-tickets and QR codes")
@RestController
@RequestMapping("/api/v1/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final BookingRepository bookingRepository;
    private final UserRepository    userRepository;
    private final TicketPdfService  pdfService;
    private final QrCodeService     qrService;

    @Operation(summary = "Download PDF e-ticket for a booking")
    @GetMapping("/{bookingId}")
    public ResponseEntity<byte[]> downloadTicket(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails principal) throws IOException {

        Booking booking = resolveBooking(bookingId, principal);

        byte[] pdf = pdfService.generate(booking);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"ticketx-booking-%d.pdf\"".formatted(bookingId))
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @Operation(summary = "Download QR code PNG for a booking")
    @GetMapping("/{bookingId}/qr")
    public ResponseEntity<byte[]> downloadQr(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserDetails principal) {

        Booking booking = resolveBooking(bookingId, principal);

        String seats = booking.getItems().stream()
                .map(i -> i.getShowSeat().getSeatLabel())
                .sorted()
                .reduce("", (a, b) -> a.isEmpty() ? b : a + "," + b);

        byte[] qr = qrService.generatePng("TICKETX:%d:%s".formatted(bookingId, seats));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"ticketx-qr-%d.png\"".formatted(bookingId))
                .contentType(MediaType.IMAGE_PNG)
                .body(qr);
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Booking resolveBooking(Long bookingId, UserDetails principal) {
        Long userId = userRepository.findByEmail(principal.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();

        return bookingRepository.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found or not yours"));
    }
}
