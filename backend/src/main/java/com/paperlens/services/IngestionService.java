package com.paperlens.services;

import com.paperlens.dto.response.UploadResponse;
import com.paperlens.exceptions.InvalidDocumentException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** ETL: Extract (read file) -> Transform (split into chunks) -> Load (embed + store). */
@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionService {

    /** Metadata key holding the source file name; also read by RagService for source labels. */
    static final String FILENAME_KEY = "filename";
    static final String USER_ID_KEY = "user_id";
    private final VectorStore vectorStore;
    private final TokenTextSplitter splitter = new TokenTextSplitter();

    public UploadResponse ingest(MultipartFile file, UUID userId) {
        String filename = file.getOriginalFilename();
        if (file.isEmpty() || filename == null) {
            throw new InvalidDocumentException("File is empty");
        }
        String lowerName = filename.toLowerCase(Locale.ROOT);
        boolean pdf = lowerName.endsWith(".pdf");
        if (!pdf && !lowerName.endsWith(".txt")) {
            throw new InvalidDocumentException("Only .pdf and .txt files are supported");
        }

        List<Document> chunks = splitter.apply(read(file, pdf));
        if (chunks.isEmpty()) {
            throw new InvalidDocumentException("No text could be extracted from the file");
        }
        chunks.forEach(chunk -> {
            chunk.getMetadata().put(FILENAME_KEY, filename);
            chunk.getMetadata().put(USER_ID_KEY, userId);
        });

        // Re-uploading a file replaces its previous chunks instead of duplicating them in search results.
        FilterExpressionBuilder builder = new FilterExpressionBuilder();

        vectorStore.delete(
                builder.and(
                        builder.eq(USER_ID_KEY, userId),
                        builder.eq(FILENAME_KEY, filename)
                ).build()
        );
        vectorStore.add(chunks); // embeds each chunk with the EmbeddingModel, then stores it

        log.info("Ingested '{}' as {} chunk(s)", filename, chunks.size());
        return new UploadResponse(filename, chunks.size());
    }

    /** Readers work on a Resource; a temp file works with every reader implementation. */
    private List<Document> read(MultipartFile file, boolean pdf) {
        Path temp = null;
        try {
            temp = Files.createTempFile("upload-", pdf ? ".pdf" : ".txt");
            file.transferTo(temp);
            return parse(new FileSystemResource(temp), pdf);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            deleteQuietly(temp);
        }
    }

    private List<Document> parse(Resource resource, boolean pdf) {
        try {
            return pdf ? new PagePdfDocumentReader(resource).get() : new TextReader(resource).get();
        } catch (RuntimeException e) {
            log.warn("Failed to parse uploaded document", e);
            throw new InvalidDocumentException("The file could not be read; it may be corrupt or password-protected");
        }
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Could not delete temp file {}", path, e);
        }
    }
}