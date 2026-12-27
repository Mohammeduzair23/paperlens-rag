package com.paperlens.repositories;

import com.paperlens.entities.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    long countByChatId(UUID chatId);
}