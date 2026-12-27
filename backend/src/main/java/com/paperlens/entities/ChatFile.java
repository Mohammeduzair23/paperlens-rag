package com.paperlens.entities;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Attachment of a library file to a chat. Read-only in Java: rows are created by
 * ChatFileRepository.attach (an idempotent INSERT ... ON CONFLICT DO NOTHING) and removed by
 * detach, or by the database when the chat or the file is deleted (ON DELETE CASCADE).
 */
@Entity
@Table(name = "chat_files")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatFile {

    @EmbeddedId
    private ChatFileId id;

    @MapsId("chatId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chat_id")
    private Chat chat;

    @MapsId("fileId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id")
    private StoredFile file;

    @Column(name = "attached_at", nullable = false, insertable = false, updatable = false)
    private Instant attachedAt;
}