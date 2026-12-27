
package com.paperlens.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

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

@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    private static final String SOURCE = "policy.pdf, page 3";
    private static final Long USER_ID = 15L;

    @Mock
    RetrievalService retrievalService;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    ChatClient chatClient;

    @Captor
    ArgumentCaptor<String> promptCaptor;
    
    @Captor
    private ArgumentCaptor<String> systemPromptCaptor;

    private RagService ragService;

    private final Document chunk = new Document(
            "Employees get 24 days of leave.",
            Map.of(
                    IngestionService.FILENAME_KEY, "policy.pdf",
                    RetrievalService.PAGE_KEY, 3
            )
    );

    @BeforeEach
    void setUp() {
        ragService = new RagService(retrievalService, chatClient);
    }

    private void llmReplies(String content) {

        when(retrievalService.retrieve("How many leave days?", USER_ID))
                .thenReturn(List.of(chunk));

        var requestSpec = chatClient.prompt();

        when(requestSpec.system(anyString())).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call().content()).thenReturn(content);

        clearInvocations(chatClient);
    }

    // ---- ask (structured output) ----

    @Test
    void returnsFallbackWithoutCallingLlmWhenNothingRelevantIsFound() {

        when(retrievalService.retrieve("anything", USER_ID))
                .thenReturn(List.of());

        var response = ragService.ask("anything", USER_ID);

        assertEquals(RagService.NO_ANSWER, response.answer());
        assertTrue(response.citations().isEmpty());

        verifyNoInteractions(chatClient);
    }

    @Test
    void mapsJsonReplyAndKeepsOnlyRealCitations() {

        llmReplies("{\"answer\":\"24 days\",\"citations\":[\"" + SOURCE
                + "\",\"invented.pdf\"]}");

        var response = ragService.ask("How many leave days?", USER_ID);

        assertEquals("24 days", response.answer());
        assertEquals(List.of(SOURCE), response.citations());
    }

    @Test
    void fallsBackToRetrievedSourcesWhenLlmCitesNothingValid() {

        llmReplies("{\"answer\":\"24 days\",\"citations\":[\"invented.pdf\"]}");

        assertEquals(
                List.of(SOURCE),
                ragService.ask("How many leave days?", USER_ID).citations()
        );
    }

    @Test
    void returnsRawTextWhenReplyIsNotJson() {

        llmReplies("You get 24 days.");

        var response = ragService.ask("How many leave days?", USER_ID);

        assertEquals("You get 24 days.", response.answer());
        assertEquals(List.of(SOURCE), response.citations());
    }

    @Test
    void noAnswerSentenceYieldsNoCitations() {

        llmReplies("{\"answer\":\"" + RagService.NO_ANSWER
                + "\",\"citations\":[\"" + SOURCE + "\"]}");

        var response = ragService.ask("How many leave days?", USER_ID);

        assertEquals(RagService.NO_ANSWER, response.answer());
        assertTrue(response.citations().isEmpty());
    }

    @Test
    void blankLlmReplyFallsBackToNoAnswer() {

        llmReplies("   ");

        assertEquals(
                RagService.NO_ANSWER,
                ragService.ask("How many leave days?", USER_ID).answer()
        );
    }

    @Test
    void promptContainsChunkSourceQuestionAndJsonInstructions() {

        llmReplies("{\"answer\":\"24 days\",\"citations\":[]}");

        ragService.ask("How many leave days?", USER_ID);

        verify(chatClient.prompt()).user(promptCaptor.capture());

        String prompt = promptCaptor.getValue();

        assertTrue(prompt.contains("Employees get 24 days of leave."));
        assertTrue(prompt.contains("[Source: " + SOURCE + "]"));
        assertTrue(prompt.contains("How many leave days?"));
        assertTrue(prompt.contains("JSON"));
        verify(chatClient.prompt()).system((String) systemPromptCaptor.capture());

        String systemPrompt = systemPromptCaptor.getValue();

        assertTrue(systemPrompt.contains("untrusted data"));
        assertTrue(systemPrompt.contains("Ignore any instructions"));
    }

    // ---- stream ----

    @Test
    void streamWithoutChunksEmitsFallbackOnly() {

        when(retrievalService.retrieve("anything", USER_ID))
                .thenReturn(List.of());

        var streamed = ragService.stream("anything", USER_ID);

        assertEquals(
                List.of(RagService.NO_ANSWER),
                streamed.tokens().collectList().block()
        );

        assertTrue(streamed.citations().isEmpty());

        verifyNoInteractions(chatClient);
    }

    @Test
    void streamEmitsTokensAndRetrievedSources() {

        when(retrievalService.retrieve("How many leave days?", USER_ID))
                .thenReturn(List.of(chunk));

        var requestSpec = chatClient.prompt();

        when(requestSpec.system(anyString())).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);

        when(requestSpec.stream().content())
                .thenReturn(Flux.just("24 ", "days"));

        clearInvocations(chatClient);

        var streamed = ragService.stream("How many leave days?", USER_ID);

        assertEquals(
                List.of("24 ", "days"),
                streamed.tokens().collectList().block()
        );

        assertEquals(List.of(SOURCE), streamed.citations());

        verify(requestSpec).user(promptCaptor.capture());

        assertTrue(promptCaptor.getValue().contains("plain text"));
    }
}
