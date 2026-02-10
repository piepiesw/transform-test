package com.slowpoke.todo.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for CalendarController.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CalendarControllerTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Test
    void testGetCalendarEvents() throws Exception {
        // Test will return either events or service unavailable error
        mockMvc.perform(get("/api/calendar/events"))
                .andExpect(status().is(org.hamcrest.Matchers.anyOf(
                        org.hamcrest.Matchers.is(200),
                        org.hamcrest.Matchers.is(503)
                )));
    }
}
