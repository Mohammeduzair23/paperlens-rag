package com.paperlens.dto.response;

/** One streamed piece of the answer. JSON-wrapped so SSE parsers cannot trim its leading spaces. */
public record StreamToken(String text) {
}