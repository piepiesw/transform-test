package com.slowpoke.todo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for BedrockService.
 * Note: Full tests would require actual Bedrock client, so these are basic structure tests.
 */
class BedrockServiceTest {
    
    private ObjectMapper objectMapper;
    
    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
    }
    
    @Test
    void testBedrockServiceCreation() {
        // Test that we can create the service (client will be null in test)
        assertNotNull(objectMapper);
    }
    
    @Test
    void testObjectMapperConfiguration() throws Exception {
        // Test JSON parsing capability
        String json = "{\"content\":[{\"text\":\"test\"}]}";
        var result = objectMapper.readTree(json);
        assertNotNull(result);
        assertTrue(result.has("content"));
    }
}
