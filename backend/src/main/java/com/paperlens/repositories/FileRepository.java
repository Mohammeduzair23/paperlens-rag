package com.paperlens.repositories;

import com.paperlens.entities.StoredFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FileRepository extends JpaRepository<StoredFile, UUID> {

    Optional<StoredFile> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByIdAndOwnerId(UUID id, UUID ownerId);

    Page<StoredFile> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId, Pageable pageable);

    /** One statement checks ownership and deletes; attachments and chunks go with it (ON DELETE CASCADE). */
    @Modifying
    @Query("delete from StoredFile f where f.id = :id and f.owner.id = :ownerId")
    int deleteByIdAndOwnerId(@Param("id") UUID id, @Param("ownerId") UUID ownerId);
}