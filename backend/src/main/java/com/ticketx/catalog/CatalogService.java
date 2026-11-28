
package com.ticketx.catalog;

import com.ticketx.catalog.CatalogDto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogService {

    private final CityRepository cityRepo;
    private final VenueRepository venueRepo;
    private final MovieRepository movieRepo;
    private final ShowRepository showRepo;
    private final ShowSeatRepository seatRepo;

    // ── Cities ────────────────────────────────────────────────────────────────

    public List<CityResponse> listCities() {
        return cityRepo.findAll().stream()
                .map(c -> new CityResponse(c.getId(), c.getName(), c.getState()))
                .toList();
    }

    // ── Movies ────────────────────────────────────────────────────────────────

    /**
     * Search the complete movie catalogue.
     * Includes movies without upcoming shows.
     * All params are optional (pass null to skip that filter).
     */
    public List<MovieSummary> searchMovies(Long cityId, String genre, String language) {

        return movieRepo.findAllByOrderByReleaseDateDesc().stream()
                .filter(movie -> genre == null || genre.isBlank()
                        || (movie.getGenre() != null
                        && movie.getGenre().equalsIgnoreCase(genre.trim())))
                .filter(movie -> language == null || language.isBlank()
                        || (movie.getLanguage() != null
                        && movie.getLanguage().equalsIgnoreCase(language.trim())))
                .map(this::toSummary)
                .toList();
    }

    public MovieDetail getMovie(Long id) {
        Movie m = movieRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Movie not found: " + id));

        return new MovieDetail(
                m.getId(),
                m.getTitle(),
                m.getGenre(),
                m.getLanguage(),
                m.getRating(),
                m.getDurationMinutes(),
                m.getReleaseDate(),
                m.getDescription(),
                m.getPosterUrl(),
                m.getAvgScore()
        );
    }

    // ── Shows for a movie in a city ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ShowSummary> getShowsForMovie(Long movieId, Long cityId, LocalDate date) {

        LocalDateTime from = (date != null)
                ? date.atStartOfDay()
                : LocalDateTime.now();

        LocalDateTime to = (date != null)
                ? date.plusDays(1).atStartOfDay()
                : from.plusDays(7);

        return showRepo.findShowsForMovieInCity(movieId, cityId, from, to).stream()
                .map(this::toShowSummary)
                .toList();
    }

    // ── Seat map ──────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public SeatMapResponse getSeatMap(Long showId) {

        Show show = showRepo.findById(showId)
                .orElseThrow(() -> new IllegalArgumentException("Show not found: " + showId));

        List<SeatInfo> seats = seatRepo.findByShowIdOrderBySeatLabel(showId).stream()
                .map(s -> new SeatInfo(
                        s.getId(),
                        s.getSeatLabel(),
                        s.getCategory(),
                        s.getPrice(),
                        s.getStatus().name()
                ))
                .toList();

        return new SeatMapResponse(
                showId,
                show.getMovie().getTitle(),
                show.getShowTime(),
                show.getVenue().getName(),
                seats
        );
    }

    // ── Admin: create ─────────────────────────────────────────────────────────

    @Transactional
    public MovieDetail createMovie(CreateMovieRequest req) {

        Movie m = Movie.builder()
                .title(req.title())
                .genre(req.genre())
                .language(req.language())
                .rating(req.rating())
                .durationMinutes(req.durationMinutes())
                .releaseDate(req.releaseDate())
                .description(req.description())
                .posterUrl(req.posterUrl())
                .avgScore(0.0)
                .build();

        m = movieRepo.save(m);

        return getMovie(m.getId());
    }

    @Transactional
    public CatalogDto.VenueResponse createVenue(CatalogDto.CreateVenueRequest req) {

        City city = cityRepo.findById(req.cityId())
                .orElseThrow(() -> new IllegalArgumentException("City not found: " + req.cityId()));

        Venue v = venueRepo.findByNameIgnoreCaseAndCityId(req.name(), req.cityId())
                .orElseGet(() -> venueRepo.save(
                        Venue.builder()
                                .name(req.name())
                                .address(req.address())
                                .city(city)
                                .totalSeats(req.totalSeats())
                                .build()
                ));

        return new CatalogDto.VenueResponse(
                v.getId(),
                v.getName(),
                v.getAddress(),
                v.getCity().getId(),
                v.getCity().getName(),
                v.getTotalSeats()
        );
    }

    @Transactional
    public CityResponse createCity(String name, String state) {

        City city = cityRepo.findByNameIgnoreCase(name)
                .orElseGet(() -> cityRepo.save(
                        City.builder()
                                .name(name)
                                .state(state)
                                .build()
                ));

        return new CityResponse(city.getId(), city.getName(), city.getState());
    }

    @Transactional
    public ShowSummary createShow(CreateShowRequest req) {

        Movie movie = movieRepo.findById(req.movieId())
                .orElseThrow(() -> new IllegalArgumentException("Movie not found"));

        Venue venue = venueRepo.findById(req.venueId())
                .orElseThrow(() -> new IllegalArgumentException("Venue not found"));

        if (showRepo.existsByVenueAndShowTime(venue, req.showTime())) {
            throw new IllegalArgumentException(
                    "A show already exists at this venue and time"
            );
        }

        Show show = Show.builder()
                .movie(movie)
                .venue(venue)
                .showTime(req.showTime())
                .basePrice(req.basePrice())
                .availableSeats(venue.getTotalSeats())
                .status(Show.ShowStatus.UPCOMING)
                .build();

        show = showRepo.save(show);

        // Generate seat rows: SILVER A–D, GOLD E–H, RECLINER I–J
        generateSeats(show, venue.getTotalSeats(), req.basePrice());

        return toShowSummary(show);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void generateSeats(Show show, int total, BigDecimal base) {

        List<ShowSeat> seats = new ArrayList<>();

        String[] rows = {
                "A", "B", "C", "D", "E",
                "F", "G", "H", "I", "J"
        };

        int seatsPerRow = Math.max(1, total / rows.length);
        int generated = 0;

        for (String row : rows) {

            String cat = row.compareTo("E") < 0
                    ? "SILVER"
                    : row.compareTo("I") < 0
                    ? "GOLD"
                    : "RECLINER";

            BigDecimal price = cat.equals("SILVER")
                    ? base
                    : cat.equals("GOLD")
                    ? base.multiply(BigDecimal.valueOf(1.5))
                    : base.multiply(BigDecimal.valueOf(2.0));

            for (int col = 1; col <= seatsPerRow && generated < total;
                 col++, generated++) {

                seats.add(
                        ShowSeat.builder()
                                .show(show)
                                .seatLabel(row + col)
                                .category(cat)
                                .price(price)
                                .status(ShowSeat.SeatStatus.AVAILABLE)
                                .build()
                );
            }
        }

        seatRepo.saveAll(seats);
    }

    private MovieSummary toSummary(Movie m) {

        return new MovieSummary(
                m.getId(),
                m.getTitle(),
                m.getGenre(),
                m.getLanguage(),
                m.getRating(),
                m.getDurationMinutes(),
                m.getReleaseDate(),
                m.getPosterUrl(),
                m.getAvgScore()
        );
    }

    private ShowSummary toShowSummary(Show s) {

        return new ShowSummary(
                s.getId(),
                s.getShowTime(),
                s.getBasePrice(),
                s.getAvailableSeats(),
                s.getVenue().getName(),
                s.getVenue().getAddress()
        );
    }
}
