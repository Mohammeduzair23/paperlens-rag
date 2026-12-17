package com.paperlens.services;

import com.paperlens.config.RagProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/** Finds the document chunks relevant to a question. */
@Slf4j
@Service
@RequiredArgsConstructor
public class RetrievalService {

    /** Metadata key written by the PDF reader (page the chunk starts on). */
    static final String PAGE_KEY = "page_number";

    private final VectorStore vectorStore;
    private final RagProperties ragProperties;

    public List<Document> retrieve(String question) {
        // The vector store embeds the question with the EmbeddingModel before searching.
        // similaritySearch is @Nullable in Spring AI, so a null result is treated as "nothing found".
        List<Document> chunks = Objects.requireNonNullElse(
                vectorStore.similaritySearch(SearchRequest.builder()
                        .query(question)
                        .topK(ragProperties.topK())
                        .similarityThreshold(ragProperties.similarityThreshold())
                        .build()),
                List.of());
        log.info("RAG retrieval found {} relevant chunk(s) (topK={}, threshold={}, questionLength={})",
                chunks.size(), ragProperties.topK(), ragProperties.similarityThreshold(), question.length());
        return chunks;
    }

    /** Human-readable origin of a chunk, e.g. "policy.pdf, page 3" (or just the filename for text files). */
    static String sourceLabel(Document chunk) {
        Object filename = chunk.getMetadata().getOrDefault(IngestionService.FILENAME_KEY, "unknown");
        Object page = chunk.getMetadata().get(PAGE_KEY);
        return page == null ? filename.toString() : "%s, page %s".formatted(filename, page);
    }
}