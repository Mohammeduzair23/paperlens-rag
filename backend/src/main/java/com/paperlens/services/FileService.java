package com.paperlens.services;

import com.paperlens.dto.response.FileResponse;
import com.paperlens.dto.response.PageResponse;
import com.paperlens.exceptions.ResourceNotFoundException;
import com.paperlens.repositories.FileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** The user's file library: list, inspect, delete. (Upload and ingestion arrive in week 2.) */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileService {

    private final FileRepository fileRepository;

    @Transactional(readOnly = true)
    public PageResponse<FileResponse> list(UUID userId, int page, int size) {
        return PageResponse.from(
                fileRepository.findByOwnerIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size)),
                FileResponse::from);
    }

    @Transactional(readOnly = true)
    public FileResponse get(UUID userId, UUID fileId) {
        return fileRepository.findByIdAndOwnerId(fileId, userId)
                .map(FileResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("File"));
    }

    /** One DELETE; the database removes the file from every chat and deletes its chunks (ON DELETE CASCADE). */
    @Transactional
    public void delete(UUID userId, UUID fileId) {
        if (fileRepository.deleteByIdAndOwnerId(fileId, userId) == 0) {
            throw new ResourceNotFoundException("File");
        }
        log.info("Deleted file {} from the library", fileId);
    }
}