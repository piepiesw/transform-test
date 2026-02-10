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
 * Integration tests for TodoController.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TodoControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    void testGetTodos() throws Exception {
        mockMvc.perform(get("/api/todos"))
                .andExpect(status().isOk());
    }
    
    @Test
    void testCreateTodo() throws Exception {
        String todoJson = """
                {
                    "title": "New Todo",
                    "duration": 60,
                    "deadline": "2026-12-31T10:00:00Z",
                    "priority": "normal"
                }
                """;
        
        mockMvc.perform(post("/api/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(todoJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New Todo"));
    }
    
    @Test
    void testCreateTodoWithMissingTitle() throws Exception {
        String todoJson = """
                {
                    "duration": 60,
                    "deadline": "2025-12-31T10:00:00Z"
                }
                """;
        
        mockMvc.perform(post("/api/todos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(todoJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
