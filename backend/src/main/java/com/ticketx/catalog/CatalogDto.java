package com.ticketx.catalog;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** All request/response DTOs for the catalog API live here as records. */
public class CatalogDto {

    // ── City ────────────────────────────────────────────────────────────────

    public record CityResponse(Long id, String name, String state) {}

    // ── Movie ────────────────────────────────────────────────────────────────

    public record MovieSummary(
            Long id,
            String title,
            String genre,
            String language,
            String rating,
            Integer durationMinutes,
            LocalDate releaseDate,
            String posterUrl,
            Double avgScore
    ) {}

    public record MovieDetail(
            Long id,
            String title,
            String genre,
            String language,
            String rating,
            Integer durationMinutes,
            LocalDate releaseDate,
            String description,
            String posterUrl,
            Double avgScore
    ) {}

    // ── Show ─────────────────────────────────────────────────────────────────

    public record ShowSummary(
            Long id,
            LocalDateTime showTime,
            BigDecimal basePrice,
            Integer availableSeats,
            String venueName,
            String venueAddress
    ) {}

    // ── Seat map ─────────────────────────────────────────────────────────────

    public record SeatInfo(
            Long id,
            String seatLabel,
            String category,
            BigDecimal price,
            String status        // "AVAILABLE" | "RESERVED" | "BOOKED"
    ) {}

    public record SeatMapResponse(
            Long showId,
            String movieTitle,
            LocalDateTime showTime,
            String venueName,
            List<SeatInfo> seats
    ) {}

    // ── Venue response ────────────────────────────────────────────────────────

    public record VenueResponse(
            Long id,
            String name,
            String address,
            Long cityId,
            String cityName,
            Integer totalSeats
    ) {}

    // ── Admin requests ───────────────────────────────────────────────────────

    public record CreateMovieRequest(
            String title,
            String genre,
            String language,
            String rating,
            Integer durationMinutes,
            LocalDate releaseDate,
            String description,
            String posterUrl
    ) {}

    public record CreateVenueRequest(
            String name,
            String address,
            Long cityId,
            Integer totalSeats
    ) {}

    public record CreateShowRequest(
            Long movieId,
            Long venueId,
            LocalDateTime showTime,
            BigDecimal basePrice
    ) {}
}
