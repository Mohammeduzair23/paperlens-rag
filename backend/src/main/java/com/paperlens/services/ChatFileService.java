package com.paperlens.services;

import com.paperlens.dto.response.ChatFileResponse;
import com.paperlens.exceptions.ResourceNotFoundException;
import com.paperlens.repositories.ChatFileRepository;
import com.paperlens.repositories.ChatRepository;
import com.paperlens.repositories.FileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Attaching library files to chats. The caller must own both the chat and the file. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatFileService {

    private final ChatRepository chatRepository;
    private final FileRepository fileRepository;
    private final ChatFileRepository chatFileRepository;

    @Transactional(readOnly = true)
    public List<ChatFileResponse> list(UUID userId, UUID chatId) {
        requireOwnedChat(userId, chatId);
        return chatFileRepository.findAllWithFileByChatId(chatId).stream()
                .map(ChatFileResponse::from)
                .toList();
    }

    /** Idempotent: attaching a file that is already attached succeeds and changes nothing. */
    @Transactional
    public void attach(UUID userId, UUID chatId, UUID fileId) {
        requireOwnedChat(userId, chatId);
        if (!fileRepository.existsByIdAndOwnerId(fileId, userId)) {
            throw new ResourceNotFoundException("File");
        }
        chatFileRepository.attach(chatId, fileId);
        log.info("Attached file {} to chat {}", fileId, chatId);
    }

    /** Removes the attachment only; the file stays in the library. Idempotent. */
    @Transactional
    public void detach(UUID userId, UUID chatId, UUID fileId) {
        requireOwnedChat(userId, chatId);
        chatFileRepository.detach(chatId, fileId);
        log.info("Detached file {} from chat {}", fileId, chatId);
    }

    private void requireOwnedChat(UUID userId, UUID chatId) {
        if (!chatRepository.existsByIdAndOwnerId(chatId, userId)) {
            throw new ResourceNotFoundException("Chat");
        }
    }
}