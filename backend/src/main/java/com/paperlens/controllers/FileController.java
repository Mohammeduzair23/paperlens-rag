package com.paperlens.controllers;

import com.paperlens.config.AuthenticatedUser;
import com.paperlens.dto.response.FileResponse;
import com.paperlens.dto.response.PageResponse;
import com.paperlens.services.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Library", description = "The files you have uploaded")
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @Operation(summary = "List my library files, newest first")
    @GetMapping
    public ResponseEntity<PageResponse<FileResponse>> list(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(fileService.list(user.id(), page, size));
    }

    @Operation(summary = "Get one library file")
    @GetMapping("/{fileId}")
    public ResponseEntity<FileResponse> get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID fileId) {
        return ResponseEntity.ok(fileService.get(user.id(), fileId));
    }

    @Operation(summary = "Delete a file from the library; it disappears from every chat")
    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID fileId) {
        fileService.delete(user.id(), fileId);
        return ResponseEntity.noContent().build();
    }
}