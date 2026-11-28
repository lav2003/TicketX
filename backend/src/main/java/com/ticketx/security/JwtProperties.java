package com.ticketx.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT settings, bound from {@code app.jwt.*} in application.yml.
 *
 * @param secret            HMAC signing key, at least 32 characters. Set JWT_SECRET in production.
 * @param expirationMinutes how long an issued token stays valid
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMinutes) {
}
