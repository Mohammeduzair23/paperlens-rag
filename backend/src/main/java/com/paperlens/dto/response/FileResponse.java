package com.paperlens.dto.response;

import com.paperlens.enums.FileStatus;
import com.paperlens.entities.StoredFile;

import java.time.Instant;
import java.util.UUID;

/** A library file as the API shows it (never the storage key or the owner). */
public record FileResponse(
        UUID id,
        String originalName,
        String contentType,
        long sizeBytes,
        FileStatus status,
        int chunkCount,
        String summary,
        Instant createdAt) {

    public static FileResponse from(StoredFile file) {
        return new FileResponse(file.getId(), file.getOriginalName(), file.getContentType(), file.getSizeBytes(),
                file.getStatus(), file.getChunkCount(), file.getSummary(), file.getCreatedAt());
    }
}