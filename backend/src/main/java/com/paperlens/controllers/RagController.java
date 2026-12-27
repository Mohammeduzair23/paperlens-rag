package com.paperlens.controllers;

import com.paperlens.repositories.UserRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.authentication.BadCredentialsException;
import com.paperlens.dto.request.AskRequest;
import com.paperlens.dto.response.AskResponse;
import com.paperlens.dto.response.StreamToken;
import com.paperlens.services.RagService;
import com.paperlens.services.StreamedAnswer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.UUID;

@Slf4j
@Tag(name = "RAG", description = "Ask questions that are answered only from the uploaded documents")
@RestController
@RequestMapping("/api/rag")
@RequiredArgsConstructor
public class RagController {

    private final RagService ragService;
    private final UserRepository userRepository;

    @Operation(summary = "Ask a question and get a structured answer with citations")
    @PostMapping("/ask")
    public ResponseEntity<AskResponse> ask(
            @Valid @RequestBody AskRequest request,
            @AuthenticationPrincipal String email) {

        UUID userId = getCurrentUserId(email);

        return ResponseEntity.ok(ragService.ask(request.question(), userId));
    }

    /**
     * Server-Sent Events: "token" events (JSON {"text": "..."}) while the answer is generated, then one
     * "citations" event (JSON array). POST because browsers' EventSource cannot send the Bearer header.
     * Clients should send {@code Accept: text/event-stream, application/json} so errors still arrive as JSON.
     */
    @Operation(summary = "Ask a question and stream the answer as Server-Sent Events")
    @PostMapping(value = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> askStream(
            @Valid @RequestBody AskRequest request,
            @AuthenticationPrincipal String email) {

        UUID userId = getCurrentUserId(email);

        StreamedAnswer answer = ragService.stream(request.question(), userId);

        return answer.tokens()
                .map(text -> event("token", new StreamToken(text)))
                .concatWith(Flux.just(event("citations", answer.citations())))
                .onErrorResume(e -> {
                    log.warn("Closing answer stream after an error: {}", e.toString());
                    return Flux.just(event("error", "The answer could not be completed"));
                });
    }

    private static ServerSentEvent<Object> event(String name, Object data) {
        return ServerSentEvent.<Object>builder().event(name).data(data).build();
    }
    private UUID getCurrentUserId(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("User not found"))
                .getId();
    }
}