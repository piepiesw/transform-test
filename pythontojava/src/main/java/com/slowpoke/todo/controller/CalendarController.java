package com.slowpoke.todo.controller;

import com.slowpoke.todo.service.McpClientService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for Calendar operations using MCP integration.
 */
@RestController
@RequestMapping("/api/calendar")
@CrossOrigin(origins = "*")
public class CalendarController {
    private static final Logger logger = LoggerFactory.getLogger(CalendarController.class);
    
    private final McpClientService mcpClientService;
    
    public CalendarController(McpClientService mcpClientService) {
        this.mcpClientService = mcpClientService;
    }
    
    /**
     * GET /api/calendar/events - Get calendar events for a date range
     */
    @GetMapping("/events")
    public ResponseEntity<?> getCalendarEvents(
            @RequestParam(defaultValue = "") String startDate,
            @RequestParam(defaultValue = "") String endDate) {
        try {
            // Check if MCP client is initialized
            if (!mcpClientService.isInitialized()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Calendar service not available. MCP client not initialized.");
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
            }
            
            // Calculate default dates if not provided
            if (startDate == null || startDate.trim().isEmpty()) {
                startDate = LocalDate.now().toString();
            }
            if (endDate == null || endDate.trim().isEmpty()) {
                endDate = LocalDate.now().plusDays(7).toString();
            }
            
            // Get calendar events
            List<Map<String, Object>> events = mcpClientService.getCalendarEvents(startDate, endDate);
            return ResponseEntity.ok(events);
            
        } catch (Exception e) {
            logger.error("Error getting calendar events", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to retrieve calendar events: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * POST /api/calendar/create - Create a calendar event
     */
    @PostMapping("/create")
    public ResponseEntity<?> createCalendarEvent(@RequestBody Map<String, Object> eventData) {
        try {
            // Check if MCP client is initialized
            if (!mcpClientService.isInitialized()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Calendar service not available. MCP client not initialized.");
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
            }
            
            // Extract required fields
            String subject = (String) eventData.get("subject");
            String start = (String) eventData.get("start");
            String end = (String) eventData.get("end");
            String body = (String) eventData.get("body");
            
            // Validate required fields
            if (subject == null || subject.trim().isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Subject is required");
                return ResponseEntity.badRequest().body(error);
            }
            
            if (start == null || start.trim().isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Start time is required");
                return ResponseEntity.badRequest().body(error);
            }
            
            if (end == null || end.trim().isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "End time is required");
                return ResponseEntity.badRequest().body(error);
            }
            
            // Build event data with Timeboxing category
            Map<String, Object> mcpEventData = new HashMap<>();
            mcpEventData.put("subject", subject);
            mcpEventData.put("start", start);
            mcpEventData.put("end", end);
            mcpEventData.put("body", body != null ? body : "");
            mcpEventData.put("categories", List.of("Timeboxing"));
            
            // Create calendar event
            Map<String, Object> result = mcpClientService.createCalendarEvent(mcpEventData);
            return ResponseEntity.ok(result);
            
        } catch (Exception e) {
            logger.error("Error creating calendar event", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to create calendar event: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
}
