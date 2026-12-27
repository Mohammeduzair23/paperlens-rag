package com.paperlens.services;

import com.paperlens.dto.response.ChatResponse;
import com.paperlens.dto.response.PageResponse;
import com.paperlens.entities.Chat;
import com.paperlens.exceptions.ResourceNotFoundException;
import com.paperlens.repositories.ChatRepository;
import com.paperlens.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Chat lifecycle. Every method takes the caller's id and only ever touches that user's chats. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    static final String DEFAULT_TITLE = "New chat";

    private final ChatRepository chatRepository;
    private final UserRepository userRepository;

    @Transactional
    public ChatResponse create(UUID userId) {
        Chat chat = chatRepository.save(new Chat(userRepository.getReferenceById(userId), DEFAULT_TITLE));
        log.info("Created chat {}", chat.getId());
        return ChatResponse.from(chat);
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatResponse> list(UUID userId, int page, int size) {
        return PageResponse.from(
                chatRepository.findByOwnerIdOrderByUpdatedAtDesc(userId, PageRequest.of(page, size)),
                ChatResponse::from);
    }

    @Transactional
    public ChatResponse rename(UUID userId, UUID chatId, String title) {
        Chat chat = chatRepository.findByIdAndOwnerId(chatId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Chat"));
        chat.rename(title.trim());
        log.info("Renamed chat {}", chatId);
        return ChatResponse.from(chat);
    }

    @Transactional
    public void delete(UUID userId, UUID chatId) {
        if (chatRepository.deleteByIdAndOwnerId(chatId, userId) == 0) {
            throw new ResourceNotFoundException("Chat");
        }
        log.info("Deleted chat {}", chatId);
    }
}