package com.ticketx.catalog;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Populates sample cities, venues, movies and shows on every startup
 * when the "sample-data" Spring profile is active (or when the env var
 * LOAD_SAMPLE_DATA=true is set — see application.yml).
 *
 * Safe to run multiple times: each city/movie/venue is looked up before
 * inserting, so duplicates are skipped.
 */
@Slf4j
@Component
@Profile("sample-data")
@RequiredArgsConstructor
public class SampleDataLoader implements ApplicationRunner {

    private final CityRepository    cityRepo;
    private final VenueRepository   venueRepo;
    private final MovieRepository   movieRepo;
    private final ShowRepository    showRepo;
    private final CatalogService    catalogService;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        log.info("SampleDataLoader: loading catalog seed data …");

        // ── Cities ────────────────────────────────────────────────────────────
        City mumbai = city("Mumbai",    "Maharashtra");
        City delhi  = city("Delhi",     "Delhi");
        City blr    = city("Bangalore", "Karnataka");

        // ── Venues ────────────────────────────────────────────────────────────
        Venue pvr1  = venue("PVR Juhu",        "Juhu, Mumbai",          mumbai, 100);
        Venue inox1 = venue("INOX Nariman",     "Nariman Point, Mumbai", mumbai, 80);
        Venue pvr2  = venue("PVR Select City",  "Saket, Delhi",          delhi,  100);
        Venue pvr3  = venue("PVR Orion",        "Rajajinagar, Bangalore", blr,   100);

        // ── Movies ────────────────────────────────────────────────────────────
        Movie kalki  = movie("Kalki 2898-AD",   "Sci-Fi",  "Telugu", "U/A", 181,
                LocalDate.of(2024, 6, 27),
                "A futuristic retelling of the Kalki avatar mythology set in 2898 AD.");
        Movie pushpa = movie("Pushpa 2",        "Action",  "Telugu", "A",   190,
                LocalDate.of(2024, 12, 5),
                "Pushpa Raj continues his rise against the red sandalwood mafia.");
        Movie dunki  = movie("Dunki",           "Drama",   "Hindi",  "U/A", 161,
                LocalDate.of(2023, 12, 21),
                "Four friends attempt the illegal 'donkey route' to reach London.");
        Movie fighter = movie("Fighter",        "Action",  "Hindi",  "U/A", 166,
                LocalDate.of(2024, 1, 25),
                "An elite Indian Air Force team battles a deadly terrorist threat.");
        Movie mufasa  = movie("Mufasa: The Lion King", "Animation", "English", "U", 118,
                LocalDate.of(2024, 12, 20),
                "The origin story of Simba's father Mufasa before his reign.");

        // ── Shows (next 7 days) ───────────────────────────────────────────────
        LocalDateTime base = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0).plusHours(2);

        show(kalki,  pvr1,  base,                          new BigDecimal("250"));
        show(kalki,  pvr1,  base.plusHours(4),             new BigDecimal("250"));
        show(kalki,  inox1, base.plusHours(1),             new BigDecimal("220"));
        show(kalki,  pvr2,  base,                          new BigDecimal("230"));
        show(kalki,  pvr3,  base.plusHours(2),             new BigDecimal("200"));

        show(pushpa, pvr1,  base.plusDays(1),              new BigDecimal("300"));
        show(pushpa, inox1, base.plusDays(1).plusHours(3), new BigDecimal("280"));
        show(pushpa, pvr2,  base.plusDays(1).plusHours(1), new BigDecimal("280"));

        show(dunki,  pvr2,  base.plusDays(2),              new BigDecimal("200"));
        show(dunki,  pvr3,  base.plusDays(2).plusHours(4), new BigDecimal("180"));

        show(fighter, pvr1, base.plusDays(3),              new BigDecimal("270"));
        show(fighter, pvr3, base.plusDays(3).plusHours(3), new BigDecimal("240"));

        show(mufasa,  pvr2, base.plusDays(1).plusHours(5), new BigDecimal("220"));
        show(mufasa,  pvr3, base.plusDays(2).plusHours(2), new BigDecimal("200"));

        log.info("SampleDataLoader: done.");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private City city(String name, String state) {
        return cityRepo.findByNameIgnoreCase(name)
                .orElseGet(() -> cityRepo.save(
                        City.builder().name(name).state(state).build()));
    }

    private Venue venue(String name, String address, City city, int seats) {
        return venueRepo.findByNameIgnoreCaseAndCityId(name, city.getId())
                .orElseGet(() -> venueRepo.save(Venue.builder()
                        .name(name).address(address)
                        .city(city).totalSeats(seats).build()));
    }

    private Movie movie(String title, String genre, String lang,
                        String rating, int mins, LocalDate release, String desc) {
        return movieRepo.findByTitleIgnoreCase(title)
                .orElseGet(() -> movieRepo.save(Movie.builder()
                        .title(title).genre(genre).language(lang)
                        .rating(rating).durationMinutes(mins)
                        .releaseDate(release).description(desc)
                        .avgScore(0.0).build()));
    }

    private void show(Movie movie, Venue venue, LocalDateTime time, BigDecimal price) {
        if (!showRepo.existsByVenueAndShowTime(venue, time)) {
            catalogService.createShow(new CatalogDto.CreateShowRequest(
                    movie.getId(), venue.getId(), time, price));
        }
    }
}
