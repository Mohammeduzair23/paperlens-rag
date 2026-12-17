package com.paperlens.config;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * CORS settings (app.cors.*).
 *
 * @param allowedOrigins browser origins allowed to call the API (the React dev server by default)
 */
@Validated
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(@DefaultValue("http://localhost:5173") @NotEmpty List<String> allowedOrigins) {
}