package com.ticketx.catalog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Adds extra demo cities with one clearly-labelled demo cinema each.
 * Seeds a small set of bookable shows without touching existing bookings.
 * Safe to rerun: cities/venues are looked up by name, and an upcoming
 * show for the same movie + venue is not duplicated.
 */
@Slf4j
@Component
@Profile("sample-data")
@RequiredArgsConstructor
public class CityExpansionSeeder implements CommandLineRunner {

    private final CityRepository cityRepository;
    private final VenueRepository venueRepository;
    private final MovieRepository movieRepository;
    private final ShowRepository showRepository;
    private final CatalogService catalogService;

    private record CitySeed(String name, String state) {}

    private static final List<CitySeed> CITIES = List.of(
            new CitySeed("Pune", "Maharashtra"),
            new CitySeed("Hyderabad", "Telangana"),
            new CitySeed("Chennai", "Tamil Nadu"),
            new CitySeed("Kolkata", "West Bengal"),
            new CitySeed("Ahmedabad", "Gujarat"),
            new CitySeed("Jaipur", "Rajasthan"),
            new CitySeed("Lucknow", "Uttar Pradesh")
    );

    private static final List<String> SAMPLE_MOVIES = List.of(
            "Kalki 2898-AD",
            "Pushpa 2",
            "Dunki",
            "Fighter",
            "Mufasa: The Lion King"
    );

    @Override
    @Transactional
    public void run(String... args) {
        for (CitySeed seed : CITIES) {
            City city = cityRepository.findByNameIgnoreCase(seed.name())
                    .orElseGet(() -> cityRepository.save(City.builder()
                            .name(seed.name())
                            .state(seed.state())
                            .build()));

            Venue venue = venueRepository
                    .findByNameIgnoreCaseAndCityId("TicketX Demo Cinema", city.getId())
                    .orElseGet(() -> venueRepository.save(Venue.builder()
                            .name("TicketX Demo Cinema")
                            .address("Demo location, " + city.getName())
                            .city(city)
                            .totalSeats(60)
                            .build()));

            seedShows(venue);
        }

        log.info("CityExpansionSeeder: extra cities and demo shows are ready.");
    }

    private void seedShows(Venue venue) {
        LocalDateTime now = LocalDateTime.now();

        for (int index = 0; index < SAMPLE_MOVIES.size(); index++) {
            String title = SAMPLE_MOVIES.get(index);
            movieRepository.findByTitleIgnoreCase(title).ifPresent(movie -> {
                boolean alreadyHasUpcomingShow =
                        showRepository.existsByMovie_IdAndVenue_IdAndShowTimeAfterAndStatus(
                                movie.getId(),
                                venue.getId(),
                                now,
                                Show.ShowStatus.UPCOMING
                        );

                if (!alreadyHasUpcomingShow) {
                    LocalDateTime showTime = now.plusDays(1)
                            .withHour(14 + (SAMPLE_MOVIES.indexOf(title) * 2))
                            .withMinute(0)
                            .withSecond(0)
                            .withNano(0);

                    catalogService.createShow(new CatalogDto.CreateShowRequest(
                            movie.getId(),
                            venue.getId(),
                            showTime,
                            new BigDecimal("180.00")
                    ));
                }
            });
        }
    }
}
