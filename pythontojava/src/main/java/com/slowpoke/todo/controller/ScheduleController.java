package com.slowpoke.todo.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.slowpoke.todo.service.BedrockService;
import com.slowpoke.todo.service.McpClientService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * REST controller for AI-powered schedule suggestions using Bedrock and MCP.
 */
@RestController
@RequestMapping("/api/schedule")
@CrossOrigin(origins = "*")
public class ScheduleController {
    private static final Logger logger = LoggerFactory.getLogger(ScheduleController.class);
    
    private final BedrockService bedrockService;
    private final McpClientService mcpClientService;
    private final ObjectMapper objectMapper;
    
    public ScheduleController(BedrockService bedrockService, McpClientService mcpClientService, ObjectMapper objectMapper) {
        this.bedrockService = bedrockService;
        this.mcpClientService = mcpClientService;
        this.objectMapper = objectMapper;
    }
    
    /**
     * POST /api/schedule/suggest - Get AI-powered time slot suggestions
     */
    @PostMapping("/suggest")
    public ResponseEntity<?> suggestSchedule(@RequestBody Map<String, Object> request) {
        try {
            // Extract request parameters
            Integer duration = (Integer) request.get("duration");
            String priority = (String) request.get("priority");
            String deadline = (String) request.get("deadline");
            
            // Validate required fields
            if (duration == null) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Duration is required");
                return ResponseEntity.badRequest().body(error);
            }
            
            if (deadline == null || deadline.trim().isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Deadline is required");
                return ResponseEntity.badRequest().body(error);
            }
            
            // Parse deadline and validate it's not in the past
            Instant deadlineInstant;
            try {
                deadlineInstant = parseDeadline(deadline);
            } catch (Exception e) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Invalid deadline format. Use ISO-8601 format or YYYY-MM-DD");
                return ResponseEntity.badRequest().body(error);
            }
            
            if (deadlineInstant.isBefore(Instant.now())) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Deadline cannot be in the past");
                return ResponseEntity.badRequest().body(error);
            }
            
            // Check if MCP client is initialized
            if (!mcpClientService.isInitialized()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Calendar service not available. AI suggestions require calendar integration.");
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
            }
            
            // Get calendar events
            String startDate = LocalDate.now().toString();
            String endDate = LocalDate.ofInstant(deadlineInstant, ZoneId.systemDefault()).toString();
            List<Map<String, Object>> events = mcpClientService.getCalendarEvents(startDate, endDate);
            
            // Filter busy events
            List<Map<String, Object>> busyEvents = events.stream()
                    .filter(e -> {
                        Boolean isCanceled = (Boolean) e.get("isCanceled");
                        String status = (String) e.get("status");
                        return (isCanceled == null || !isCanceled) && 
                               (status != null && (status.equals("Busy") || status.equals("OOF")));
                    })
                    .toList();
            
            // Build Korean-language prompt for Bedrock
            String now = Instant.now().toString();
            String priorityLabel = getPriorityLabel(priority);
            
            StringBuilder busyEventsStr = new StringBuilder();
            for (Map<String, Object> event : busyEvents) {
                busyEventsStr.append(String.format("- %s: %s ~ %s\n", 
                    event.get("subject"),
                    event.get("start"),
                    event.get("end")
                ));
            }
            
            String prompt = String.format("""
                현재 시각: %s
                
                다음 조건에 맞는 작업 시간을 추천해주세요:
                - 작업 소요 시간: %d분
                - 우선순위: %s
                - 마감 기한: %s
                
                이미 일정이 있는 시간:
                %s
                
                고려사항:
                - 업무 시간은 09:00-18:00
                - 점심 시간은 11:30-13:00
                - 이미 잡힌 일정과 겹치지 않아야 함
                - 우선순위가 높을수록 더 빨리 배치
                - 마감 기한 전에 완료 가능해야 함
                
                3개의 추천 시간대를 다음 JSON 형식으로만 응답해주세요 (다른 설명 없이):
                [
                  {
                    "start": "2024-01-15T10:00:00Z",
                    "end": "2024-01-15T11:00:00Z",
                    "reason": "아침 시간대로 집중력이 높은 시간입니다"
                  }
                ]
                """,
                now, duration, priorityLabel, deadline, 
                busyEventsStr.length() > 0 ? busyEventsStr.toString() : "(없음)"
            );
            
            // Call Bedrock AI
            String aiResponse = bedrockService.askBedrock(prompt);
            
            // Parse JSON array from response
            List<Map<String, Object>> suggestions = parseJsonFromResponse(aiResponse);
            
            if (suggestions.isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Failed to parse AI suggestions");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
            }
            
            // Return suggestions
            Map<String, Object> response = new HashMap<>();
            response.put("suggestions", suggestions);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            logger.error("Error generating schedule suggestions", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to generate suggestions: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * Get Korean priority label.
     */
    private String getPriorityLabel(String priority) {
        if (priority == null) return "보통";
        
        return switch (priority.toLowerCase()) {
            case "urgent" -> "긴급";
            case "high" -> "높음";
            case "low" -> "낮음";
            default -> "보통";
        };
    }
    
    /**
     * Parse JSON array from AI response text.
     * Extracts JSON array using regex pattern.
     */
    private List<Map<String, Object>> parseJsonFromResponse(String response) {
        try {
            // Try to find JSON array in the response
            Pattern pattern = Pattern.compile("\\[\\s*\\{[^\\]]+\\}\\s*\\]", Pattern.DOTALL);
            Matcher matcher = pattern.matcher(response);
            
            if (matcher.find()) {
                String jsonStr = matcher.group();
                JsonNode jsonNode = objectMapper.readTree(jsonStr);
                
                List<Map<String, Object>> suggestions = new ArrayList<>();
                if (jsonNode.isArray()) {
                    for (JsonNode node : jsonNode) {
                        suggestions.add(objectMapper.convertValue(node, Map.class));
                    }
                }
                return suggestions;
            }
            
            // If no JSON array found, try parsing the entire response
            JsonNode jsonNode = objectMapper.readTree(response);
            if (jsonNode.isArray()) {
                List<Map<String, Object>> suggestions = new ArrayList<>();
                for (JsonNode node : jsonNode) {
                    suggestions.add(objectMapper.convertValue(node, Map.class));
                }
                return suggestions;
            }
            
        } catch (Exception e) {
            logger.error("Failed to parse JSON from AI response", e);
        }
        
        return Collections.emptyList();
    }
    
    /**
     * Parse deadline from various formats:
     * - ISO-8601: "2024-01-15T00:00:00Z"
     * - Date only: "2024-01-15" (will be treated as start of day in system timezone)
     */
    private Instant parseDeadline(String deadline) {
        try {
            // Try parsing as full ISO-8601 instant
            return Instant.parse(deadline);
        } catch (Exception e) {
            // Try parsing as date only (YYYY-MM-DD)
            LocalDate date = LocalDate.parse(deadline);
            return date.atStartOfDay(ZoneId.systemDefault()).toInstant();
        }
    }
}
