package com.paperlens.repositories;

import com.paperlens.entities.ChatFile;
import com.paperlens.entities.ChatFileId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ChatFileRepository extends JpaRepository<ChatFile, ChatFileId> {

    /** Files attached to a chat, newest attachment first. join fetch loads each file in the same query (no N+1). */
    @Query("select cf from ChatFile cf join fetch cf.file where cf.id.chatId = :chatId order by cf.attachedAt desc")
    List<ChatFile> findAllWithFileByChatId(@Param("chatId") UUID chatId);

    /** Idempotent and race-free: attaching an already attached file does nothing. */
    @Modifying
    @Query(value = "insert into chat_files (chat_id, file_id, attached_at) values (:chatId, :fileId, now()) "
            + "on conflict do nothing", nativeQuery = true)
    int attach(@Param("chatId") UUID chatId, @Param("fileId") UUID fileId);

    @Modifying
    @Query("delete from ChatFile cf where cf.id.chatId = :chatId and cf.id.fileId = :fileId")
    int detach(@Param("chatId") UUID chatId, @Param("fileId") UUID fileId);
}