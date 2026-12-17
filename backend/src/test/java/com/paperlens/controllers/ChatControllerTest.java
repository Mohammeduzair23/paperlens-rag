package com.paperlens.controllers;

import com.paperlens.services.ChatService;
import com.paperlens.services.JwtService;
import com.paperlens.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
@Import(SecurityConfig.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void returnsAnswerAsDto() throws Exception {
        when(chatService.ask("hi")).thenReturn("hello");
        when(jwtService.extractEmail("valid-token")).thenReturn(Optional.of("user@example.com"));

        mockMvc.perform(get("/api/chat")
                        .header("Authorization", "Bearer valid-token")
                        .param("q", "hi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("hello"));
    }

    @Test
    void missingQuestionIsBadRequest() throws Exception {
        when(jwtService.extractEmail("valid-token")).thenReturn(Optional.of("user@example.com"));

        mockMvc.perform(get("/api/chat")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankQuestionIsBadRequest() throws Exception {
        when(jwtService.extractEmail("valid-token")).thenReturn(Optional.of("user@example.com"));

        mockMvc.perform(get("/api/chat")
                        .header("Authorization", "Bearer valid-token")
                        .param("q", "   "))
                .andExpect(status().isBadRequest());
    }
}