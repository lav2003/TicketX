package com.ticketx.catalog;

import com.ticketx.catalog.CatalogDto.*;
import com.ticketx.catalog.CatalogDto.VenueResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin-only catalog management endpoints.
 * SecurityConfig already restricts /api/v1/admin/** to ADMIN role.
 */
@Tag(name = "Admin Catalog", description = "Admin-only catalog management")
@RestController
@RequestMapping("/api/v1/admin/catalog")
@RequiredArgsConstructor
public class AdminCatalogController {

    private final CatalogService   service;
    private final VenueRepository  venueRepository;

    // GET /api/v1/admin/catalog/venues?cityId=1  (used by frontend show form)
    @Operation(summary = "List venues by city")
    @GetMapping("/venues")
    public List<VenueResponse> listVenues(@RequestParam(required = false) Long cityId) {
        var venues = cityId != null
                ? venueRepository.findByCityId(cityId)
                : venueRepository.findAll();
        return venues.stream()
                .map(v -> new VenueResponse(v.getId(), v.getName(), v.getAddress(),
                        v.getCity().getId(), v.getCity().getName(), v.getTotalSeats()))
                .toList();
    }

    // POST /api/v1/admin/catalog/movies
    @PostMapping("/movies")
    @ResponseStatus(HttpStatus.CREATED)
    public MovieDetail createMovie(@RequestBody @Valid CreateMovieRequest req) {
        return service.createMovie(req);
    }

    // POST /api/v1/admin/catalog/cities
    @PostMapping("/cities")
    @ResponseStatus(HttpStatus.CREATED)
    public CityResponse createCity(
            @RequestParam String name,
            @RequestParam(required = false, defaultValue = "") String state
    ) {
        return service.createCity(name, state);
    }

    // POST /api/v1/admin/catalog/venues
    @PostMapping("/venues")
    @ResponseStatus(HttpStatus.CREATED)
    public VenueResponse createVenue(@RequestBody @Valid CreateVenueRequest req) {
        return service.createVenue(req);
    }

    // POST /api/v1/admin/catalog/shows
    @PostMapping("/shows")
    @ResponseStatus(HttpStatus.CREATED)
    public ShowSummary createShow(@RequestBody @Valid CreateShowRequest req) {
        return service.createShow(req);
    }
}
