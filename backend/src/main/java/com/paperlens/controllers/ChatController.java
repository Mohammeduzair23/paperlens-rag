package com.paperlens.controllers;

import com.paperlens.config.AuthenticatedUser;
import com.paperlens.dto.request.RenameChatRequest;
import com.paperlens.dto.response.ChatResponse;
import com.paperlens.dto.response.PageResponse;
import com.paperlens.services.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Chats", description = "Create, list, rename and delete chats")
@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @Operation(summary = "Create an empty chat")
    @PostMapping
    public ResponseEntity<ChatResponse> create(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(chatService.create(user.id()));
    }

    @Operation(summary = "List my chats, most recently updated first")
    @GetMapping
    public ResponseEntity<PageResponse<ChatResponse>> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(chatService.list(user.id(), page, size));
    }

    @Operation(summary = "Rename a chat (automatic naming will no longer change it)")
    @PatchMapping("/{chatId}")
    public ResponseEntity<ChatResponse> rename(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID chatId,
            @Valid @RequestBody RenameChatRequest request) {
        return ResponseEntity.ok(chatService.rename(user.id(), chatId, request.title()));
    }

    @Operation(summary = "Delete a chat and its messages; library files are kept")
    @DeleteMapping("/{chatId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID chatId) {
        chatService.delete(user.id(), chatId);
        return ResponseEntity.noContent().build();
    }
}