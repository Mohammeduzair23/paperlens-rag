package com.paperlens.services;

import com.paperlens.dto.response.UploadResponse;
import com.paperlens.exceptions.InvalidDocumentException;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** ETL: Extract (read file) -> Transform (split into chunks) -> Load (embed + store). */
@Service
public class IngestionService {

    private final VectorStore vectorStore;
    private final TokenTextSplitter splitter = new TokenTextSplitter();

    public IngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public UploadResponse ingest(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (file.isEmpty() || filename == null) {
            throw new InvalidDocumentException("File is empty");
        }
        String lower = filename.toLowerCase();
        boolean pdf = lower.endsWith(".pdf");
        if (!pdf && !lower.endsWith(".txt")) {
            throw new InvalidDocumentException("Only .pdf and .txt files are supported");
        }

        // Readers work on a Resource; a temp file works with every reader implementation.
        Path temp = null;
        try {
            temp = Files.createTempFile("upload-", pdf ? ".pdf" : ".txt");
            file.transferTo(temp);
            Resource resource = new FileSystemResource(temp);

            List<Document> pages = pdf ? new PagePdfDocumentReader(resource).get() : new TextReader(resource).get();
            List<Document> chunks = splitter.apply(pages);
            if (chunks.isEmpty()) {
                throw new InvalidDocumentException("No text could be extracted from the file");
            }
            chunks.forEach(chunk -> chunk.getMetadata().put("filename", filename));

            vectorStore.add(chunks); // embeds each chunk with the EmbeddingModel, then stores it
            return new UploadResponse(filename, chunks.size());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // temp file cleanup is best-effort
                }
            }
        }
    }
}