package com.ticketx.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import com.ticketx.booking.Booking;
import com.ticketx.booking.BookingRepository;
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

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.admin.email=pay-admin@test.com",
        "app.admin.password=Admin@12345",
        // Use a fake key — Razorpay API calls are NOT made in tests
        // (we test everything except the actual Razorpay HTTP call)
        "app.razorpay.key-id=rzp_test_fake",
        "app.razorpay.key-secret=test_secret_32chars_minimum_here"
})
class PaymentFlowTest {

    @Autowired MockMvc          mvc;
    @Autowired ObjectMapper     mapper;
    @Autowired BookingRepository bookingRepo;
    @Autowired PaymentRepository paymentRepo;
    @Autowired CityRepository    cityRepo;
    @Autowired VenueRepository   venueRepo;
    @Autowired MovieRepository   movieRepo;
    @Autowired CatalogService    catalogService;

    private String userToken;
    private Long   bookingId;

    @BeforeEach
    void setup() throws Exception {
        // Register user
        String email = "payuser_" + UUID.randomUUID() + "@test.com";
        mvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Pay User\",\"email\":\"%s\",\"password\":\"Pass@1234\"}".formatted(email)));
        userToken = loginToken(email, "Pass@1234");

        // Build show + seats
        String uid = UUID.randomUUID().toString().substring(0, 6);
        City city = cityRepo.save(City.builder().name("PayCity_" + uid).state("S").build());
        Venue venue = venueRepo.save(Venue.builder()
                .name("PayVenue_" + uid).address("x").city(city).totalSeats(20).build());
        com.ticketx.catalog.Movie movie = movieRepo.save(com.ticketx.catalog.Movie.builder()
                .title("PayMovie_" + uid).genre("Action").language("Hindi")
                .rating("U/A").durationMinutes(120)
                .releaseDate(java.time.LocalDate.now()).avgScore(0.0).build());

        CatalogDto.ShowSummary show = catalogService.createShow(new CatalogDto.CreateShowRequest(
                movie.getId(), venue.getId(), LocalDateTime.now().plusDays(5), new BigDecimal("150")));

        // Get seat IDs
        MvcResult seatsResult = mvc.perform(get("/api/v1/catalog/shows/" + show.id() + "/seats"))
                .andReturn();
        Long seatId = mapper.readTree(seatsResult.getResponse().getContentAsString())
                .get("seats").get(0).get("id").asLong();

        // Lock and confirm a booking (bypasses Razorpay — just sets up a CONFIRMED booking)
        String lockBody = "{\"showId\":%d,\"seatIds\":[%d]}".formatted(show.id(), seatId);
        MvcResult lockResult = mvc.perform(post("/api/v1/bookings/lock")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON).content(lockBody))
                .andReturn();
        String lockToken = JsonPath.read(lockResult.getResponse().getContentAsString(), "$.lockToken");

        MvcResult confirmResult = mvc.perform(post("/api/v1/bookings/confirm")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lockToken\":\"%s\"}".formatted(lockToken)))
                .andReturn();
        bookingId = mapper.readTree(confirmResult.getResponse().getContentAsString()).get("id").asLong();
    }

    // ── tests ─────────────────────────────────────────────────────────────────

    /**
     * We cannot call the real Razorpay API in tests, so we directly insert a
     * Payment record and test the webhook and verify endpoints.
     */
    @Test
    void webhook_with_valid_signature_marks_booking_paid() throws Exception {
        // Insert a fake Payment record (simulates what /initiate would create)
        Booking booking = bookingRepo.findById(bookingId).orElseThrow();
        String fakeOrderId = "order_" + UUID.randomUUID().toString().substring(0, 8);
        Payment payment = Payment.builder()
                .booking(booking)
                .razorpayOrderId(fakeOrderId)
                .amount(booking.getTotalAmount())
                .status(Payment.PaymentStatus.CREATED)
                .build();
        paymentRepo.save(payment);

        // Build a valid Razorpay webhook payload
        String fakePaymentId = "pay_" + UUID.randomUUID().toString().substring(0, 8);
        String rawBody = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "%s",
                        "order_id": "%s"
                      }
                    }
                  }
                }
                """.formatted(fakePaymentId, fakeOrderId);

        String signature = hmac(rawBody, "test_secret_32chars_minimum_here");

        mvc.perform(post("/api/v1/payments/webhook")
                        .header("X-Razorpay-Signature", signature)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody))
                .andExpect(status().isOk());

        // Booking should now be PAID
        Booking updated = bookingRepo.findById(bookingId).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(Booking.BookingStatus.PAID);
    }

    @Test
    void webhook_with_invalid_signature_returns_401() throws Exception {
        String rawBody = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"p\",\"order_id\":\"o\"}}}}";

        mvc.perform(post("/api/v1/payments/webhook")
                        .header("X-Razorpay-Signature", "bad_signature")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rawBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void verify_with_valid_hmac_marks_booking_paid() throws Exception {
        Booking booking = bookingRepo.findById(bookingId).orElseThrow();
        String fakeOrderId   = "order_" + UUID.randomUUID().toString().substring(0, 8);
        String fakePaymentId = "pay_"   + UUID.randomUUID().toString().substring(0, 8);

        Payment payment = Payment.builder()
                .booking(booking)
                .razorpayOrderId(fakeOrderId)
                .amount(booking.getTotalAmount())
                .status(Payment.PaymentStatus.CREATED)
                .build();
        paymentRepo.save(payment);

        // Razorpay verify signature = HMAC of "orderId|paymentId"
        String message   = fakeOrderId + "|" + fakePaymentId;
        String signature = hmac(message, "test_secret_32chars_minimum_here");

        mvc.perform(post("/api/v1/payments/verify")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "razorpayOrderId": "%s",
                                  "razorpayPaymentId": "%s",
                                  "razorpaySignature": "%s"
                                }
                                """.formatted(fakeOrderId, fakePaymentId, signature)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        Booking updated = bookingRepo.findById(bookingId).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(Booking.BookingStatus.PAID);
    }

    @Test
    void payment_endpoints_require_auth() throws Exception {
        mvc.perform(post("/api/v1/payments/initiate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":1}"))
                .andExpect(status().isUnauthorized());
    }

    // ── helper ────────────────────────────────────────────────────────────────

    private String loginToken(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk()).andReturn();
        return JsonPath.read(r.getResponse().getContentAsString(), "$.token");
    }

    private String hmac(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
