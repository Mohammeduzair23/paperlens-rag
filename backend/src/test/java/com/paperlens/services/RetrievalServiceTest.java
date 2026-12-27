package com.paperlens.services;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;

import com.paperlens.config.RagProperties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RetrievalServiceTest {

    @Mock
    private VectorStore vectorStore;

    private RetrievalService retrievalService;

    private final Long userId = 15L;

    @BeforeEach
    void setUp() {
        RagProperties properties = new RagProperties(4, 0.5);
        retrievalService = new RetrievalService(vectorStore, properties);
    }
    @Test
    void returnsRetrievedChunks() {

        // Arrange: Prepare sample document chunks.
        List<Document> expectedChunks = List.of(
                new Document("Employees get 24 days of leave."),
                new Document("Annual leave must be approved by a manager.")
        );

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(expectedChunks);

        // Act: Ask the retrieval service to search.
        List<Document> actualChunks =
                retrievalService.retrieve("How many leave days?", userId);

        // Assert: Verify the returned chunks.
        assertEquals(2, actualChunks.size());
        assertEquals(expectedChunks, actualChunks);
    }
    @Test
    void appliesUserIdFilterWhenSearching() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of());

        retrievalService.retrieve("How many leave days?", userId);

        ArgumentCaptor<SearchRequest> requestCaptor =
                ArgumentCaptor.forClass(SearchRequest.class);

        verify(vectorStore).similaritySearch(requestCaptor.capture());

        Filter.Expression expression =
                (Filter.Expression) requestCaptor.getValue().getFilterExpression();

        assertEquals(Filter.ExpressionType.EQ, expression.type());

        Filter.Key key = (Filter.Key) expression.left();
        Filter.Value value = (Filter.Value) expression.right();

        assertEquals("user_id", key.key());
        assertEquals(userId, value.value());
    }
    @Test
    void usesConfiguredTopKAndSimilarityThreshold() {

        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(List.of());

        retrievalService.retrieve("How many leave days?", userId);

        ArgumentCaptor<SearchRequest> requestCaptor =
                ArgumentCaptor.forClass(SearchRequest.class);

        verify(vectorStore).similaritySearch(requestCaptor.capture());

        SearchRequest request = requestCaptor.getValue();

        assertEquals(4, request.getTopK());
        assertEquals(0.5, request.getSimilarityThreshold());
        assertEquals("How many leave days?", request.getQuery());
    }
    @Test
    void returnsEmptyListWhenNoChunksAreFound() {
        when(vectorStore.similaritySearch(any(SearchRequest.class)))
                .thenReturn(null);

        List<Document> actualChunks =
                retrievalService.retrieve("Unknown question", userId);

        assertEquals(List.of(), actualChunks);
    }
    @Test
    void createsSourceLabelWithFilenameAndPageNumber() {
        Document chunk = new Document(
                "Annual leave is 24 days.",
                java.util.Map.of(
                        "filename", "policy.pdf",
                        "page_number", 3
                )
        );

        assertEquals(
                "policy.pdf, page 3",
                RetrievalService.sourceLabel(chunk)
        );
    }
    @Test
    void createsSourceLabelWithFilenameWhenPageNumberIsMissing() {
        Document chunk = new Document(
                "Employee leave policy.",
                java.util.Map.of(
                        "filename", "employee.txt"
                )
        );

        assertEquals(
                "employee.txt",
                RetrievalService.sourceLabel(chunk)
        );
    }
}