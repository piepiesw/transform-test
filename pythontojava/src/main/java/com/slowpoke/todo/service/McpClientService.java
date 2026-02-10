package com.slowpoke.todo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * MCP (Model Context Protocol) client for Outlook calendar integration.
 * Communicates with aws-outlook-mcp server via stdin/stdout using JSON-RPC protocol.
 */
@Service
public class McpClientService {
    private static final Logger logger = LoggerFactory.getLogger(McpClientService.class);
    
    @Value("${mcp.outlook.command:/Users/piepiesw/.toolbox/bin/aws-outlook-mcp}")
    private String mcpCommand;
    
    private final ObjectMapper objectMapper;
    private Process mcpProcess;
    private BufferedWriter stdin;
    private BufferedReader stdout;
    private final AtomicInteger requestId = new AtomicInteger(1);
    private final Object lock = new Object();
    private boolean initialized = false;
    
    public McpClientService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    /**
     * Initialize MCP session by starting the process and sending initialize request.
     */
    @PostConstruct
    public void init() {
        try {
            logger.info("Initializing MCP client with command: {}", mcpCommand);
            
            // Check if MCP command exists
            File mcpFile = new File(mcpCommand);
            if (!mcpFile.exists()) {
                logger.warn("⚠️  MCP server not found at: {}. Calendar features will be disabled.", mcpCommand);
                return;
            }
            
            // Start MCP server process
            ProcessBuilder pb = new ProcessBuilder(mcpCommand);
            pb.redirectErrorStream(false);
            mcpProcess = pb.start();
            
            // Set up stdin/stdout streams
            stdin = new BufferedWriter(new OutputStreamWriter(mcpProcess.getOutputStream()));
            stdout = new BufferedReader(new InputStreamReader(mcpProcess.getInputStream()));
            
            // Send initialize request
            initializeSession();
            
            logger.info("✅ MCP client initialized successfully");
            initialized = true;
            
        } catch (Exception e) {
            logger.error("⚠️  Failed to initialize MCP client: {}. Calendar features will be disabled.", e.getMessage());
            logger.debug("MCP initialization error details:", e);
        }
    }
    
    /**
     * Send JSON-RPC initialize request to MCP server.
     */
    private void initializeSession() throws IOException {
        Map<String, Object> request = new HashMap<>();
        request.put("jsonrpc", "2.0");
        request.put("id", requestId.getAndIncrement());
        request.put("method", "initialize");
        
        Map<String, Object> params = new HashMap<>();
        params.put("protocolVersion", "2024-11-05");
        params.put("clientInfo", Map.of(
                "name", "slowpoke-todo",
                "version", "1.0.0"
        ));
        params.put("capabilities", Map.of());
        request.put("params", params);
        
        sendRequest(request);
        readResponse(); // Read and discard initialize response
    }
    
    /**
     * Call a tool on the MCP server.
     * 
     * @param toolName name of the tool to call
     * @param arguments tool arguments
     * @return tool response as JsonNode
     * @throws IOException if communication fails
     */
    public JsonNode callTool(String toolName, Map<String, Object> arguments) throws IOException {
        if (!initialized) {
            throw new IOException("MCP client not initialized");
        }
        
        synchronized (lock) {
            Map<String, Object> request = new HashMap<>();
            request.put("jsonrpc", "2.0");
            request.put("id", requestId.getAndIncrement());
            request.put("method", "tools/call");
            
            Map<String, Object> params = new HashMap<>();
            params.put("name", toolName);
            params.put("arguments", arguments);
            request.put("params", params);
            
            sendRequest(request);
            return readResponse();
        }
    }
    
    /**
     * Get calendar events for a date range.
     * 
     * @param startDate start date in ISO format
     * @param endDate end date in ISO format
     * @return list of calendar events
     * @throws IOException if MCP call fails
     */
    public List<Map<String, Object>> getCalendarEvents(String startDate, String endDate) throws IOException {
        Map<String, Object> args = new HashMap<>();
        args.put("start_date", startDate);
        args.put("end_date", endDate);
        
        JsonNode response = callTool("calendar_view", args);
        
        // Parse response
        JsonNode resultNode = response.get("result");
        if (resultNode != null) {
            JsonNode contentArray = resultNode.get("content");
            if (contentArray != null && contentArray.isArray() && contentArray.size() > 0) {
                JsonNode firstContent = contentArray.get(0);
                JsonNode textNode = firstContent.get("text");
                if (textNode != null) {
                    // Parse the JSON string in the text field
                    String jsonText = textNode.asText();
                    JsonNode eventsNode = objectMapper.readTree(jsonText);
                    
                    List<Map<String, Object>> events = new ArrayList<>();
                    if (eventsNode.isArray()) {
                        for (JsonNode eventNode : eventsNode) {
                            events.add(objectMapper.convertValue(eventNode, Map.class));
                        }
                    }
                    return events;
                }
            }
        }
        
        return Collections.emptyList();
    }
    
    /**
     * Create a calendar event.
     * 
     * @param eventData event data with subject, start, end, body, categories
     * @return response from MCP server
     * @throws IOException if MCP call fails
     */
    public Map<String, Object> createCalendarEvent(Map<String, Object> eventData) throws IOException {
        // Add operation parameter required by MCP server
        Map<String, Object> args = new HashMap<>(eventData);
        args.put("operation", "create");
        
        JsonNode response = callTool("calendar_meeting", args);
        
        // Parse response
        JsonNode resultNode = response.get("result");
        if (resultNode != null) {
            return objectMapper.convertValue(resultNode, Map.class);
        }
        
        return Collections.emptyMap();
    }
    
    /**
     * Send a JSON-RPC request to MCP server.
     */
    private void sendRequest(Map<String, Object> request) throws IOException {
        String json = objectMapper.writeValueAsString(request);
        logger.debug("Sending MCP request: {}", json);
        
        stdin.write(json);
        stdin.newLine();
        stdin.flush();
    }
    
    /**
     * Read a JSON-RPC response from MCP server.
     */
    private JsonNode readResponse() throws IOException {
        String line = stdout.readLine();
        if (line == null) {
            throw new IOException("MCP server closed connection");
        }
        
        logger.debug("Received MCP response: {}", line);
        return objectMapper.readTree(line);
    }
    
    /**
     * Check if MCP client is initialized and ready.
     */
    public boolean isInitialized() {
        return initialized;
    }
    
    /**
     * Clean up MCP resources.
     */
    @PreDestroy
    public void cleanup() {
        if (mcpProcess != null) {
            try {
                if (stdin != null) {
                    stdin.close();
                }
                if (stdout != null) {
                    stdout.close();
                }
                mcpProcess.destroy();
                mcpProcess.waitFor();
                logger.info("MCP client closed");
            } catch (Exception e) {
                logger.error("Error closing MCP client", e);
            }
        }
    }
}
