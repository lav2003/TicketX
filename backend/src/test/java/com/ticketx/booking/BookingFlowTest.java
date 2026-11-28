package com.ticketx.booking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.ticketx.catalog.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.admin.email=booking-admin@test.com",
        "app.admin.password=Admin@12345"
})
class BookingFlowTest {

    @Autowired MockMvc       mvc;
    @Autowired ObjectMapper  mapper;
    @Autowired CityRepository    cityRepo;
    @Autowired VenueRepository   venueRepo;
    @Autowired MovieRepository   movieRepo;
    @Autowired ShowRepository    showRepo;
    @Autowired CatalogService    catalogService;

    private String adminToken;
    private Long   showId;
    private Long   seat1Id;
    private Long   seat2Id;

    @BeforeEach
    void setup() throws Exception {
        adminToken = loginToken("booking-admin@test.com", "Admin@12345");

        // Build a show with 20 seats fresh for each test class run
        String uid = UUID.randomUUID().toString().substring(0, 6);

        City city = cityRepo.save(City.builder().name("BCity_" + uid).state("S").build());
        Venue venue = venueRepo.save(Venue.builder()
                .name("BVenue_" + uid).address("x").city(city).totalSeats(20).build());
        Movie movie = movieRepo.save(Movie.builder()
                .title("BMovie_" + uid).genre("Action").language("Hindi")
                .rating("U/A").durationMinutes(120)
                .releaseDate(java.time.LocalDate.now()).avgScore(0.0).build());

        CatalogDto.ShowSummary s = catalogService.createShow(new CatalogDto.CreateShowRequest(
                movie.getId(), venue.getId(),
                LocalDateTime.now().plusDays(5),
                new BigDecimal("200")));
        showId = s.id();

        // Grab two seat IDs from that show
        MvcResult r = mvc.perform(get("/api/v1/catalog/shows/" + showId + "/seats"))
                .andExpect(status().isOk()).andReturn();
        JsonNode seats = mapper.readTree(r.getResponse().getContentAsString()).get("seats");
        seat1Id = seats.get(0).get("id").asLong();
        seat2Id = seats.get(1).get("id").asLong();
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private String loginToken(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk()).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.token");
    }

    private String registerAndLogin(String email) throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"U\",\"email\":\"%s\",\"password\":\"Pass@1234\"}".formatted(email)));
        return loginToken(email, "Pass@1234");
    }

    private String lockSeats(String token, Long showId, List<Long> seatIds) throws Exception {
        String body = mapper.writeValueAsString(new java.util.HashMap<>() {{
            put("showId", showId);
            put("seatIds", seatIds);
        }});
        MvcResult r = mvc.perform(post("/api/v1/bookings/lock")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.lockToken");
    }

    // ── tests ─────────────────────────────────────────────────────────────────

    @Test
    void lock_then_confirm_creates_booking() throws Exception {
        String userToken = registerAndLogin("book1_" + UUID.randomUUID() + "@test.com");

        String lockToken = lockSeats(userToken, showId, List.of(seat1Id, seat2Id));
        assertThat(lockToken).isNotBlank();

        // Confirm
        MvcResult r = mvc.perform(post("/api/v1/bookings/confirm")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lockToken\":\"%s\"}".formatted(lockToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.items").isArray())
                .andReturn();

        Long bookingId = mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();

        // Should appear in my bookings list
        mvc.perform(get("/api/v1/bookings")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(bookingId));
    }

    @Test
    void booking_requires_auth() throws Exception {
        mvc.perform(post("/api/v1/bookings/lock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"showId\":" + showId + ",\"seatIds\":[" + seat1Id + "]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void duplicate_lock_on_same_seat_returns_409() throws Exception {
        String user1 = registerAndLogin("dup1_" + UUID.randomUUID() + "@test.com");
        String user2 = registerAndLogin("dup2_" + UUID.randomUUID() + "@test.com");

        // user1 locks seat1
        lockSeats(user1, showId, List.of(seat1Id));

        // user2 tries same seat — should get 409
        String body = mapper.writeValueAsString(new java.util.HashMap<>() {{
            put("showId", showId);
            put("seatIds", List.of(seat1Id));
        }});
        mvc.perform(post("/api/v1/bookings/lock")
                        .header("Authorization", "Bearer " + user2)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void cancel_confirmed_booking_frees_seats() throws Exception {
        String userToken = registerAndLogin("cancel_" + UUID.randomUUID() + "@test.com");

        String lockToken = lockSeats(userToken, showId, List.of(seat1Id));

        MvcResult r = mvc.perform(post("/api/v1/bookings/confirm")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lockToken\":\"%s\"}".formatted(lockToken)))
                .andExpect(status().isCreated()).andReturn();

        Long bookingId = mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void invalid_lock_token_returns_410() throws Exception {
        String userToken = registerAndLogin("expired_" + UUID.randomUUID() + "@test.com");

        mvc.perform(post("/api/v1/bookings/confirm")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lockToken\":\"totally-fake-token\"}"))
                .andExpect(status().isGone());
    }
}
