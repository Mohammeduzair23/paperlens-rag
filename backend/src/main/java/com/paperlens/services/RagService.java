package com.paperlens.services;

import com.paperlens.config.RagProperties;
import com.paperlens.dto.response.AskResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RAG: embed the question and similarity-search the vector store, inject the retrieved
 * chunks into a prompt template, and let the LLM answer from that context only.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    static final String NO_ANSWER = "I couldn't find that in the uploaded documents.";

    private static final PromptTemplate PROMPT_TEMPLATE =
            new PromptTemplate(new ClassPathResource("prompts/rag-prompt.st"));

    private final VectorStore vectorStore;
    private final ChatClient chatClient;
    private final RagProperties ragProperties;

    public AskResponse ask(String question) {
        // The vector store embeds the question with the EmbeddingModel before searching.
        List<Document> chunks = vectorStore.similaritySearch(SearchRequest.builder()
                .query(question)
                .topK(ragProperties.topK())
                .similarityThreshold(ragProperties.similarityThreshold())
                .build());
        log.info("RAG retrieval found {} relevant chunk(s) (topK={}, threshold={}, questionLength={})",
                chunks.size(), ragProperties.topK(), ragProperties.similarityThreshold(), question.length());

        if (chunks.isEmpty()) {
            return new AskResponse(NO_ANSWER);
        }

        String prompt = PROMPT_TEMPLATE.render(Map.of(
                "context", buildContext(chunks),
                "question", question));
        String answer = chatClient.prompt().user(prompt).call().content();
        log.debug("LLM answered ({} characters)", answer == null ? 0 : answer.length());
        return new AskResponse(answer);
    }

    private String buildContext(List<Document> chunks) {
        return chunks.stream()
                .map(chunk -> "[Source: %s]%n%s".formatted(
                        chunk.getMetadata().getOrDefault("filename", "unknown"), chunk.getText()))
                .collect(Collectors.joining("\n\n---\n\n"));
    }
}