package com.paperlens.controllers;

import com.paperlens.config.AuthenticatedUser;
import com.paperlens.dto.response.ChatFileResponse;
import com.paperlens.services.ChatFileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Chat files", description = "Attach library files to a chat, or detach them")
@RestController
@RequestMapping("/api/chats/{chatId}/files")
@RequiredArgsConstructor
public class ChatFileController {

    private final ChatFileService chatFileService;

    @Operation(summary = "List the files attached to a chat, newest attachment first")
    @GetMapping
    public ResponseEntity<List<ChatFileResponse>> list(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID chatId) {
        return ResponseEntity.ok(chatFileService.list(user.id(), chatId));
    }

    @Operation(summary = "Attach a library file to a chat (idempotent)")
    @PutMapping("/{fileId}")
    public ResponseEntity<Void> attach(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID chatId, @PathVariable UUID fileId) {
        chatFileService.attach(user.id(), chatId, fileId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Detach a file from a chat; it stays in the library")
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> detach(
            @AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID chatId, @PathVariable UUID fileId) {
        chatFileService.detach(user.id(), chatId, fileId);
        return ResponseEntity.noContent().build();
    }
}