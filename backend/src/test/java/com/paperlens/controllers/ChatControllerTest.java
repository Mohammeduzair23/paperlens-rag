package com.paperlens.controllers;

import com.paperlens.services.ChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatService chatService;

    @Test
    void returnsAnswerAsDto() throws Exception {
        when(chatService.ask("hi")).thenReturn("hello");

        mockMvc.perform(get("/api/chat").param("q", "hi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("hello"));
    }

    @Test
    void missingQuestionIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/chat"))
                .andExpect(status().isBadRequest());
    }
}
