package com.ticketx.auth;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowTest {

    private static final String PASSWORD = "password123";

    @Autowired
    MockMvc mvc;

    private String newEmail() {
        return "user-" + UUID.randomUUID() + "@example.com";
    }

    private String registerBody(String email) {
        return """
                {"name":"Test User","email":"%s","password":"%s"}
                """.formatted(email, PASSWORD);
    }

    private String loginBody(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private String registerAndGetToken(String email) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/register")
                        .contentType(APPLICATION_JSON).content(registerBody(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    @Test
    void registerThenMeReturnsTheProfile() throws Exception {
        String email = newEmail();
        String token = registerAndGetToken(email);

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void registeringTheSameEmailTwiceIsRejected() throws Exception {
        String email = newEmail();
        registerAndGetToken(email);

        mvc.perform(post("/api/v1/auth/register").contentType(APPLICATION_JSON).content(registerBody(email)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidRegistrationIsRejectedWithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"not-an-email","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginWorksWithTheRightPasswordAndFailsWithTheWrongOne() throws Exception {
        String email = newEmail();
        registerAndGetToken(email);

        mvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content(loginBody(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"));

        mvc.perform(post("/api/v1/auth/login").contentType(APPLICATION_JSON).content(loginBody(email, "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointNeedsAToken() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void tamperedTokenIsRejected() throws Exception {
        String token = registerAndGetToken(newEmail());

        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void normalUserCannotEnterTheAdminArea() throws Exception {
        String token = registerAndGetToken(newEmail());

        mvc.perform(get("/api/v1/admin/ping").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
