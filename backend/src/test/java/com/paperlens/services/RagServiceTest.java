package com.paperlens.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    private static final String SOURCE = "policy.pdf, page 3";

    @Mock
    RetrievalService retrievalService;
    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    ChatClient chatClient;
    @Captor
    ArgumentCaptor<String> promptCaptor;

    private RagService ragService;
    private final Document chunk = new Document("Employees get 24 days of leave.",
            Map.of(IngestionService.FILENAME_KEY, "policy.pdf", RetrievalService.PAGE_KEY, 3));

    @BeforeEach
    void setUp() {
        ragService = new RagService(retrievalService, chatClient);
    }

    private void llmReplies(String content) {
        when(retrievalService.retrieve("How many leave days?")).thenReturn(List.of(chunk));
        when(chatClient.prompt().user(anyString()).call().content()).thenReturn(content);
    }

    // ---- ask (structured output) ----

    @Test
    void returnsFallbackWithoutCallingLlmWhenNothingRelevantIsFound() {
        when(retrievalService.retrieve("anything")).thenReturn(List.of());

        var response = ragService.ask("anything");

        assertEquals(RagService.NO_ANSWER, response.answer());
        assertTrue(response.citations().isEmpty());
        verifyNoInteractions(chatClient);
    }

    @Test
    void mapsJsonReplyAndKeepsOnlyRealCitations() {
        llmReplies("{\"answer\":\"24 days\",\"citations\":[\"" + SOURCE + "\",\"invented.pdf\"]}");

        var response = ragService.ask("How many leave days?");

        assertEquals("24 days", response.answer());
        assertEquals(List.of(SOURCE), response.citations());
    }

    @Test
    void fallsBackToRetrievedSourcesWhenLlmCitesNothingValid() {
        llmReplies("{\"answer\":\"24 days\",\"citations\":[\"invented.pdf\"]}");

        assertEquals(List.of(SOURCE), ragService.ask("How many leave days?").citations());
    }

    @Test
    void returnsRawTextWhenReplyIsNotJson() {
        llmReplies("You get 24 days.");

        var response = ragService.ask("How many leave days?");

        assertEquals("You get 24 days.", response.answer());
        assertEquals(List.of(SOURCE), response.citations());
    }

    @Test
    void noAnswerSentenceYieldsNoCitations() {
        llmReplies("{\"answer\":\"" + RagService.NO_ANSWER + "\",\"citations\":[\"" + SOURCE + "\"]}");

        var response = ragService.ask("How many leave days?");

        assertEquals(RagService.NO_ANSWER, response.answer());
        assertTrue(response.citations().isEmpty());
    }

    @Test
    void blankLlmReplyFallsBackToNoAnswer() {
        llmReplies("   ");

        assertEquals(RagService.NO_ANSWER, ragService.ask("How many leave days?").answer());
    }

    @Test
    void promptContainsChunkSourceQuestionAndJsonInstructions() {
        llmReplies("{\"answer\":\"24 days\",\"citations\":[]}");

        ragService.ask("How many leave days?");

        verify(chatClient.prompt()).user(promptCaptor.capture());
        String prompt = promptCaptor.getValue();
        assertTrue(prompt.contains("Employees get 24 days of leave."));
        assertTrue(prompt.contains("[Source: " + SOURCE + "]"));
        assertTrue(prompt.contains("How many leave days?"));
        assertTrue(prompt.contains("JSON"));
    }

    // ---- stream ----

    @Test
    void streamWithoutChunksEmitsFallbackOnly() {
        when(retrievalService.retrieve("anything")).thenReturn(List.of());

        var streamed = ragService.stream("anything");

        assertEquals(List.of(RagService.NO_ANSWER), streamed.tokens().collectList().block());
        assertTrue(streamed.citations().isEmpty());
        verifyNoInteractions(chatClient);
    }

    @Test
    void streamEmitsTokensAndRetrievedSources() {
        when(retrievalService.retrieve("How many leave days?")).thenReturn(List.of(chunk));
        when(chatClient.prompt().user(anyString()).stream().content()).thenReturn(Flux.just("24 ", "days"));

        var streamed = ragService.stream("How many leave days?");

        assertEquals(List.of("24 ", "days"), streamed.tokens().collectList().block());
        assertEquals(List.of(SOURCE), streamed.citations());
        verify(chatClient.prompt()).user(promptCaptor.capture());
        assertTrue(promptCaptor.getValue().contains("plain text"));
    }
}