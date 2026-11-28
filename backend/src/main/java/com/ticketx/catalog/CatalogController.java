package com.ticketx.catalog;

import com.ticketx.catalog.CatalogDto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.time.LocalDate;
import java.util.List;

/**
 * Public catalog endpoints — no authentication required.
 */
@Tag(name = "catalog", description = "Public catalog browsing")
@RestController
@RequestMapping("/api/v1/catalog")
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService service;

    // GET /api/v1/catalog/cities
    @GetMapping("/cities")
    public List<CityResponse> cities() {
        return service.listCities();
    }

    // GET /api/v1/catalog/movies?cityId=1&genre=Action&language=Hindi
    @GetMapping("/movies")
    public List<MovieSummary> movies(
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String language
    ) {
        return service.searchMovies(cityId, genre, language);
    }

    // GET /api/v1/catalog/movies/42
    @GetMapping("/movies/{id}")
    public MovieDetail movie(@PathVariable Long id) {
        return service.getMovie(id);
    }

    // GET /api/v1/catalog/movies/42/shows?cityId=1&date=2026-11-10
    @GetMapping("/movies/{movieId}/shows")
    public List<ShowSummary> shows(
            @PathVariable Long movieId,
            @RequestParam Long cityId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return service.getShowsForMovie(movieId, cityId, date);
    }

    // GET /api/v1/catalog/shows/7/seats
    @GetMapping("/shows/{showId}/seats")
    public SeatMapResponse seatMap(@PathVariable Long showId) {
        return service.getSeatMap(showId);
    }
}
