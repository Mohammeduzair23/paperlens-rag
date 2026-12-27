package com.paperlens.dto.response;

import com.paperlens.entities.Chat;

import java.time.Instant;
import java.util.UUID;

public record ChatResponse(UUID id, String title, Instant createdAt, Instant updatedAt) {

    public static ChatResponse from(Chat chat) {
        return new ChatResponse(chat.getId(), chat.getTitle(), chat.getCreatedAt(), chat.getUpdatedAt());
    }
}