package com.ticketx.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 150) String email,
        // bcrypt only uses the first 72 bytes of a password
        @NotBlank @Size(min = 8, max = 72) String password,
        @Size(max = 20) String phone) {
}
