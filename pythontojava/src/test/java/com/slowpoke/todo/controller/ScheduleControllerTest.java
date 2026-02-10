package com.slowpoke.todo.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for ScheduleController.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ScheduleControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    void testSuggestScheduleWithMissingDuration() throws Exception {
        String requestJson = """
                {
                    "priority": "normal",
                    "deadline": "2025-12-31T10:00:00Z"
                }
                """;
        
        mockMvc.perform(post("/api/schedule/suggest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
