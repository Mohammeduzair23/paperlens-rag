package com.paperlens.services;

import reactor.core.publisher.Flux;

import java.util.List;

/**
 * An answer that is still being generated.
 *
 * @param tokens    the answer text as the LLM produces it
 * @param citations sources of the retrieved chunks, known before generation starts
 */
public record StreamedAnswer(Flux<String> tokens, List<String> citations) {
}