package com.paperlens.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

/**
 * Retrieval settings (app.rag.*).
 *
 * @param topK                maximum number of chunks passed to the LLM
 * @param similarityThreshold minimum cosine similarity (0-1) for a chunk to count as relevant
 */
@Validated
@ConfigurationProperties(prefix = "app.rag")
public record RagProperties(
        @DefaultValue("4") @Min(1) @Max(20) int topK,
        @DefaultValue("0.5") @DecimalMin("0.0") @DecimalMax("1.0") double similarityThreshold) {
}
