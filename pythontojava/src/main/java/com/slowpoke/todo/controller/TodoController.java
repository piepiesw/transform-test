package com.slowpoke.todo.controller;

import com.slowpoke.todo.model.Todo;
import com.slowpoke.todo.service.TodoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for Todo CRUD operations.
 * Provides endpoints for managing todos stored in JSON file.
 */
@RestController
@RequestMapping("/api/todos")
@CrossOrigin(origins = "*")
public class TodoController {
    private static final Logger logger = LoggerFactory.getLogger(TodoController.class);
    
    private final TodoService todoService;
    
    public TodoController(TodoService todoService) {
        this.todoService = todoService;
    }
    
    /**
     * GET /api/todos - Get all todos
     */
    @GetMapping
    public ResponseEntity<?> getTodos() {
        try {
            List<Todo> todos = todoService.getTodos();
            return ResponseEntity.ok(todos);
        } catch (Exception e) {
            logger.error("Error getting todos", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to retrieve todos: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * POST /api/todos - Create a new todo
     */
    @PostMapping
    public ResponseEntity<?> createTodo(@RequestBody Todo todo) {
        try {
            // Validate required fields
            if (todo.getTitle() == null || todo.getTitle().trim().isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Title is required");
                return ResponseEntity.badRequest().body(error);
            }
            
            if (todo.getDeadline() == null || todo.getDeadline().trim().isEmpty()) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Deadline is required");
                return ResponseEntity.badRequest().body(error);
            }
            
            // Validate deadline is not in the past
            try {
                Instant deadline = parseDeadline(todo.getDeadline());
                if (deadline.isBefore(Instant.now())) {
                    Map<String, String> error = new HashMap<>();
                    error.put("error", "Deadline cannot be in the past");
                    return ResponseEntity.badRequest().body(error);
                }
            } catch (Exception e) {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Invalid deadline format. Use ISO-8601 format or YYYY-MM-DD");
                return ResponseEntity.badRequest().body(error);
            }
            
            // Generate ID and set defaults
            todo.setId(String.valueOf(System.currentTimeMillis()));
            if (todo.getStatus() == null || todo.getStatus().trim().isEmpty()) {
                todo.setStatus("pending");
            }
            todo.setCreatedAt(Instant.now().toString());
            
            // Add todo
            Todo created = todoService.addTodo(todo);
            return ResponseEntity.ok(created);
            
        } catch (Exception e) {
            logger.error("Error creating todo", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to create todo: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * DELETE /api/todos/{todoId} - Delete a todo
     */
    @DeleteMapping("/{todoId}")
    public ResponseEntity<?> deleteTodo(@PathVariable String todoId) {
        try {
            boolean deleted = todoService.deleteTodo(todoId);
            if (deleted) {
                Map<String, String> response = new HashMap<>();
                response.put("message", "Todo deleted successfully");
                return ResponseEntity.ok(response);
            } else {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Todo not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }
        } catch (Exception e) {
            logger.error("Error deleting todo", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to delete todo: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }
    
    /**
     * PATCH /api/todos/{todoId} - Update a todo
     */
    @PatchMapping("/{todoId}")
    public ResponseEntity<?> updateTodo(@PathVariable String todoId, @RequestBody Map<String, Object> updates) {
        try {
            // Build partial todo with updates
            Todo partialTodo = new Todo();
            
            if (updates.containsKey("title")) {
                partialTodo.setTitle((String) updates.get("title"));
            }
            if (updates.containsKey("duration")) {
                partialTodo.setDuration((Integer) updates.get("duration"));
            }
            if (updates.containsKey("deadline")) {
                partialTodo.setDeadline((String) updates.get("deadline"));
            }
            if (updates.containsKey("priority")) {
                partialTodo.setPriority((String) updates.get("priority"));
            }
            if (updates.containsKey("status")) {
                partialTodo.setStatus((String) updates.get("status"));
            }
            
            Todo updated = todoService.updateTodo(todoId, partialTodo);
            if (updated != null) {
                return ResponseEntity.ok(updated);
            } else {
                Map<String, String> error = new HashMap<>();
                error.put("error", "Todo not found");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }
        } catch (Exception e) {
            logger.error("Error updating todo", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Failed to update todo: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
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
