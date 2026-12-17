package com.paperlens.controllers;

import com.paperlens.dto.request.AskRequest;
import com.paperlens.dto.response.ChatResponse;
import com.paperlens.services.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Chat", description = "Direct LLM access, not grounded in the uploaded documents")
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @Operation(summary = "Send a prompt straight to the LLM")
    @GetMapping
    public ResponseEntity<ChatResponse> chat(
            @RequestParam("q") @NotBlank @Size(max = AskRequest.MAX_QUESTION_LENGTH) String question) {
        return ResponseEntity.ok(new ChatResponse(chatService.ask(question)));
    }
}