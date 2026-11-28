
package com.ticketx.booking;

import com.ticketx.booking.BookingDto.*;
import com.ticketx.booking.SeatLockService.LockPayload;
import com.ticketx.catalog.SeatStatusPublisher;
import com.ticketx.catalog.Show;
import com.ticketx.catalog.ShowRepository;
import com.ticketx.catalog.ShowSeat;
import com.ticketx.catalog.ShowSeatRepository;
import com.ticketx.domain.User;
import com.ticketx.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final SeatLockService lockService;
    private final BookingRepository bookingRepo;
    private final ShowRepository showRepo;
    private final ShowSeatRepository seatRepo;
    private final UserRepository userRepo;
    private final SeatStatusPublisher seatStatusPublisher;

    // Step 1: Lock seats (Redis)

    public LockResponse lockSeats(LockSeatsRequest req, Long userId) {

        Show show = showRepo.findById(req.showId())
                .orElseThrow(() -> new IllegalArgumentException("Show not found"));

        List<ShowSeat> seats = seatRepo.findAllById(req.seatIds());

        if (seats.size() != req.seatIds().size()) {
            throw new IllegalArgumentException("One or more seat IDs are invalid");
        }

        seats.forEach(s -> {
            if (!s.getShow().getId().equals(req.showId())) {
                throw new IllegalArgumentException(
                        "Seat " + s.getSeatLabel() + " does not belong to this show");
            }

            if (s.getStatus() != ShowSeat.SeatStatus.AVAILABLE) {
                throw new SeatLockService.SeatAlreadyLockedException(
                        "Seat " + s.getSeatLabel() + " is not available");
            }
        });

        BigDecimal total = seats.stream()
                .map(ShowSeat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String token = lockService.lockSeats(
                req.showId(),
                req.seatIds(),
                userId
        );

        return new LockResponse(
                token,
                show.getId(),
                seats.stream().map(ShowSeat::getSeatLabel).toList(),
                total,
                SeatLockService.LOCK_SECONDS
        );
    }

    // Step 2: Confirm booking (write to DB)

    @Transactional
    public BookingResponse confirmBooking(ConfirmBookingRequest req, Long userId) {

        LockPayload payload = lockService.getPayload(req.lockToken());

        if (!payload.userId().equals(userId)) {
            throw new IllegalArgumentException(
                    "Lock token does not belong to this user");
        }

        Show show = showRepo.findById(payload.showId())
                .orElseThrow(() -> new IllegalArgumentException("Show not found"));

        List<ShowSeat> seats = seatRepo.findAllById(payload.seatIds());

        seats.forEach(s -> {
            if (s.getStatus() != ShowSeat.SeatStatus.AVAILABLE) {
                lockService.releaseLock(payload);

                throw new SeatLockService.SeatAlreadyLockedException(
                        "Seat " + s.getSeatLabel() + " was booked by someone else");
            }
        });

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        BigDecimal total = seats.stream()
                .map(ShowSeat::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Booking booking = Booking.builder()
                .user(user)
                .show(show)
                .totalAmount(total)
                .status(Booking.BookingStatus.CONFIRMED)
                .confirmedAt(Instant.now())
                .build();

        List<BookingItem> items = seats.stream()
                .map(seat -> BookingItem.builder()
                        .booking(booking)
                        .showSeat(seat)
                        .priceAtBooking(seat.getPrice())
                        .build())
                .toList();

        booking.setItems(items);

        bookingRepo.save(booking);

        // Mark seats as BOOKED and broadcast event

        seats.forEach(s -> {
            s.setStatus(ShowSeat.SeatStatus.BOOKED);

            seatStatusPublisher.publish(
                    show.getId(),
                    s.getId(),
                    "BOOKED"
            );
        });

        seatRepo.saveAll(seats);

        show.setAvailableSeats(
                show.getAvailableSeats() - seats.size()
        );

        showRepo.save(show);

        // Release Redis lock keys without broadcasting AVAILABLE

        lockService.releaseLockKeysOnly(payload);

        return toResponse(booking);
    }

    // My bookings

    @Transactional(readOnly = true)
    public List<BookingSummary> myBookings(Long userId) {

        return bookingRepo.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toSummary)
                .toList();
    }

    // Get individual booking

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long bookingId, Long userId) {

        return bookingRepo.findByIdAndUserId(bookingId, userId)
                .map(this::toResponse)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found"));
    }

    // Cancel booking

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId) {

        Booking booking = bookingRepo.findByIdAndUserId(bookingId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Booking not found"));

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED) {
            throw new IllegalArgumentException("Booking is already cancelled");
        }

        if (booking.getStatus() == Booking.BookingStatus.PENDING) {
            throw new IllegalArgumentException("Booking is not confirmed yet");
        }

        if (booking.getShow().getShowTime()
                .isBefore(java.time.LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Cannot cancel a booking after the show has started");
        }

        booking.setStatus(Booking.BookingStatus.CANCELLED);

        // Free seats and broadcast AVAILABLE event

        booking.getItems().forEach(item -> {

            item.getShowSeat().setStatus(
                    ShowSeat.SeatStatus.AVAILABLE
            );

            seatRepo.save(item.getShowSeat());

            seatStatusPublisher.publish(
                    booking.getShow().getId(),
                    item.getShowSeat().getId(),
                    "AVAILABLE"
            );
        });

        Show show = booking.getShow();

        show.setAvailableSeats(
                show.getAvailableSeats() + booking.getItems().size()
        );

        showRepo.save(show);

        bookingRepo.save(booking);

        return toResponse(booking);
    }

    // Booking response mapper

    private BookingResponse toResponse(Booking b) {

        List<BookingItemResponse> items = b.getItems()
                .stream()
                .map(i -> new BookingItemResponse(
                        i.getShowSeat().getId(),
                        i.getShowSeat().getSeatLabel(),
                        i.getShowSeat().getCategory(),
                        i.getPriceAtBooking()
                ))
                .toList();

        return new BookingResponse(
                b.getId(),
                b.getShow().getId(),
                b.getShow().getMovie().getTitle(),
                b.getShow().getVenue().getName(),
                b.getShow().getShowTime(),
                items,
                b.getTotalAmount(),
                b.getStatus().name(),
                b.getCreatedAt(),
                b.getConfirmedAt()
        );
    }

    // Booking summary mapper

    private BookingSummary toSummary(Booking b) {

        return new BookingSummary(
                b.getId(),
                b.getShow().getMovie().getTitle(),
                b.getShow().getVenue().getName(),
                b.getShow().getShowTime(),
                b.getItems().size(),
                b.getTotalAmount(),
                b.getStatus().name(),
                b.getCreatedAt()
        );
    }
}
