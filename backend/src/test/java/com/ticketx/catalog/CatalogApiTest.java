package com.ticketx.catalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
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

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Seed an admin account the same way the app does it in production
@TestPropertySource(properties = {
        "app.admin.email=catalog-admin@test.com",
        "app.admin.password=Admin@12345"
})
class CatalogApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private String adminToken;

    @BeforeEach
    void obtainAdminToken() throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"catalog-admin@test.com","password":"Admin@12345"}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        adminToken = JsonPath.read(r.getResponse().getContentAsString(), "$.token");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Long createCity(String name) throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/admin/catalog/cities")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("name", name).param("state", "TestState"))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long createMovie(String title) throws Exception {
        String body = """
                {"title":"%s","genre":"Action","language":"Hindi","rating":"U/A",
                 "durationMinutes":120,"releaseDate":"2024-01-01",
                 "description":"Test","posterUrl":""}
                """.formatted(title);
        MvcResult r = mvc.perform(post("/api/v1/admin/catalog/movies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long createVenue(Long cityId, String name) throws Exception {
        String body = """
                {"name":"%s","address":"123 Test St","cityId":%d,"totalSeats":20}
                """.formatted(name, cityId);
        MvcResult r = mvc.perform(post("/api/v1/admin/catalog/venues")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        return mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();
    }

    private String uid() { return UUID.randomUUID().toString().substring(0, 8); }

    // ── tests ─────────────────────────────────────────────────────────────────

    @Test
    void cities_endpoint_is_public_no_auth_needed() throws Exception {
        mvc.perform(get("/api/v1/catalog/cities"))
                .andExpect(status().isOk());
    }

    @Test
    void create_city_then_appears_in_list() throws Exception {
        String name = "City_" + uid();
        createCity(name);

        MvcResult r = mvc.perform(get("/api/v1/catalog/cities"))
                .andExpect(status().isOk()).andReturn();

        JsonNode arr = mapper.readTree(r.getResponse().getContentAsString());
        boolean found = false;
        for (JsonNode c : arr) { if (name.equals(c.get("name").asText())) { found = true; break; } }
        assertThat(found).isTrue();
    }

    @Test
    void create_movie_and_fetch_detail() throws Exception {
        String title = "Movie_" + uid();
        Long id = createMovie(title);

        mvc.perform(get("/api/v1/catalog/movies/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.genre").value("Action"));
    }

    @Test
    void search_movies_returns_200() throws Exception {
        mvc.perform(get("/api/v1/catalog/movies").param("genre", "Action"))
                .andExpect(status().isOk());
    }

    @Test
    void create_show_generates_seats() throws Exception {
        Long cityId  = createCity("ShowCity_" + uid());
        Long movieId = createMovie("ShowMovie_" + uid());
        Long venueId = createVenue(cityId, "ShowVenue_" + uid());

        String showTime = LocalDateTime.now().plusDays(2)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

        String body = """
                {"movieId":%d,"venueId":%d,"showTime":"%s","basePrice":200}
                """.formatted(movieId, venueId, showTime);

        MvcResult r = mvc.perform(post("/api/v1/admin/catalog/shows")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();

        Long showId = mapper.readTree(r.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/v1/catalog/shows/" + showId + "/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seats").isArray())
                .andExpect(jsonPath("$.seats[0].status").value("AVAILABLE"));
    }

    @Test
    void duplicate_show_slot_returns_400() throws Exception {
        Long cityId  = createCity("DupCity_" + uid());
        Long movieId = createMovie("DupMovie_" + uid());
        Long venueId = createVenue(cityId, "DupVenue_" + uid());

        String showTime = LocalDateTime.now().plusDays(4)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        String body = """
                {"movieId":%d,"venueId":%d,"showTime":"%s","basePrice":200}
                """.formatted(movieId, venueId, showTime);

        // first — created
        mvc.perform(post("/api/v1/admin/catalog/shows")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        // second — same venue + time = 400
        mvc.perform(post("/api/v1/admin/catalog/shows")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void admin_endpoint_blocked_without_token() throws Exception {
        mvc.perform(post("/api/v1/admin/catalog/cities").param("name", "Hacked"))
                .andExpect(status().isUnauthorized());
    }
}
