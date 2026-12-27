package com.paperlens.repositories;

import com.paperlens.entities.Chat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ChatRepository extends JpaRepository<Chat, UUID> {

    Optional<Chat> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);

    Page<Chat> findByOwnerIdOrderByUpdatedAtDesc(UUID ownerId, Pageable pageable);

    /** One statement checks ownership and deletes; messages and attachments go with it (ON DELETE CASCADE). */
    @Modifying
    @Query("delete from Chat c where c.id = :id and c.owner.id = :ownerId")
    int deleteByIdAndOwnerId(@Param("id") UUID id, @Param("ownerId") UUID ownerId);
}