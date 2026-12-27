package com.paperlens.dto.response;

import com.paperlens.entities.ChatFile;

import java.time.Instant;

public record ChatFileResponse(FileResponse file, Instant attachedAt) {

    public static ChatFileResponse from(ChatFile chatFile) {
        return new ChatFileResponse(FileResponse.from(chatFile.getFile()), chatFile.getAttachedAt());
    }
}