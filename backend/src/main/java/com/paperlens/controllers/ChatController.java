package com.paperlens.controllers;

import com.paperlens.dto.response.ChatResponse;
import com.paperlens.services.ChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public ResponseEntity<ChatResponse> chat(@RequestParam("q") String question) {
        return ResponseEntity.ok(new ChatResponse(chatService.ask(question)));
    }
}
