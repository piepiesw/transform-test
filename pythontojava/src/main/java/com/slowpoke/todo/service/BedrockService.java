package com.slowpoke.todo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for interacting with AWS Bedrock (Claude 3.5 Sonnet) for AI-powered schedule suggestions.
 */
@Service
public class BedrockService {
    private static final Logger logger = LoggerFactory.getLogger(BedrockService.class);
    private static final String MODEL_ID = "anthropic.claude-3-5-sonnet-20241022-v2:0";
    private static final String ANTHROPIC_VERSION = "bedrock-2023-05-31";
    private static final int MAX_TOKENS = 1024;
    
    private final BedrockRuntimeClient bedrockClient;
    private final ObjectMapper objectMapper;
    
    public BedrockService(BedrockRuntimeClient bedrockClient, ObjectMapper objectMapper) {
        this.bedrockClient = bedrockClient;
        this.objectMapper = objectMapper;
    }
    
    /**
     * Send a prompt to AWS Bedrock Claude model and get AI response.
     * 
     * @param prompt the prompt to send to the AI
     * @return the AI-generated response text
     * @throws Exception if API call fails or response parsing fails
     */
    public String askBedrock(String prompt) throws Exception {
        try {
            // Build request body for Claude API
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("anthropic_version", ANTHROPIC_VERSION);
            requestBody.put("max_tokens", MAX_TOKENS);
            
            // Add messages array with user prompt
            Map<String, Object> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);
            requestBody.put("messages", List.of(message));
            
            // Serialize request to JSON
            String requestJson = objectMapper.writeValueAsString(requestBody);
            logger.debug("Bedrock request: {}", requestJson);
            
            // Create invoke model request
            InvokeModelRequest invokeRequest = InvokeModelRequest.builder()
                    .modelId(MODEL_ID)
                    .body(SdkBytes.fromUtf8String(requestJson))
                    .build();
            
            // Call Bedrock API
            InvokeModelResponse response = bedrockClient.invokeModel(invokeRequest);
            
            // Parse response
            String responseBody = response.body().asUtf8String();
            logger.debug("Bedrock response: {}", responseBody);
            
            // Extract text from response JSON
            JsonNode responseJson = objectMapper.readTree(responseBody);
            JsonNode contentArray = responseJson.get("content");
            
            if (contentArray != null && contentArray.isArray() && contentArray.size() > 0) {
                JsonNode firstContent = contentArray.get(0);
                JsonNode textNode = firstContent.get("text");
                if (textNode != null) {
                    return textNode.asText();
                }
            }
            
            throw new Exception("Failed to extract text from Bedrock response");
            
        } catch (Exception e) {
            logger.error("Error calling Bedrock API", e);
            throw e;
        }
    }
    
    /**
     * Clean up Bedrock client resources.
     */
    @PreDestroy
    public void cleanup() {
        if (bedrockClient != null) {
            try {
                bedrockClient.close();
                logger.info("Bedrock client closed");
            } catch (Exception e) {
                logger.error("Error closing Bedrock client", e);
            }
        }
    }
}
