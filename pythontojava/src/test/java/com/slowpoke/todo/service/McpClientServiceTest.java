package com.slowpoke.todo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for McpClientService.
 * Note: Full integration tests would require actual MCP server.
 */
class McpClientServiceTest {
    
    private ObjectMapper objectMapper;
    
    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
    }
    
    @Test
    void testMcpClientServiceCreation() {
        McpClientService service = new McpClientService(objectMapper);
        assertNotNull(service);
    }
    
    @Test
    void testIsInitializedReturnsFalseBeforeInit() {
        McpClientService service = new McpClientService(objectMapper);
        assertFalse(service.isInitialized(), "MCP client should not be initialized before init() is called");
    }
}
