package com.paperlens.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * JWT settings (app.jwt.*). Validated at startup so a weak or missing secret fails fast.
 *
 * @param secret       HMAC signing secret, at least 32 characters (HS256 needs a 256-bit key)
 * @param expirationMs token lifetime in milliseconds
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32) String secret,
        @Positive long expirationMs) {
}