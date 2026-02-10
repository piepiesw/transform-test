package com.slowpoke.todo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.slowpoke.todo.model.Todo;
import com.slowpoke.todo.model.TodosData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for TodoService.
 */
class TodoServiceTest {
    
    @TempDir
    Path tempDir;
    
    private TodoService todoService;
    private Path todosFile;
    
    @BeforeEach
    void setUp() throws IOException {
        todosFile = tempDir.resolve("test-todos.json");
        ObjectMapper objectMapper = new ObjectMapper();
        todoService = new TodoService(objectMapper, todosFile.toString());
        todoService.init();
    }
    
    @Test
    void testInitCreatesEmptyFile() {
        assertTrue(Files.exists(todosFile), "Todos file should be created");
    }
    
    @Test
    void testAddTodo() throws IOException {
        Todo todo = new Todo("1", "Test Todo", 60, "2025-12-31T10:00:00Z", 
                            "normal", "pending", "2025-01-01T10:00:00Z");
        
        Todo added = todoService.addTodo(todo);
        
        assertNotNull(added);
        assertEquals("Test Todo", added.getTitle());
        
        List<Todo> todos = todoService.getTodos();
        assertEquals(1, todos.size());
    }
    
    @Test
    void testGetTodos() throws IOException {
        assertEquals(0, todoService.getTodos().size());
    }
    
    @Test
    void testDeleteTodo() throws IOException {
        Todo todo = new Todo("1", "Test Todo", 60, "2025-12-31T10:00:00Z", 
                            "normal", "pending", "2025-01-01T10:00:00Z");
        todoService.addTodo(todo);
        
        boolean deleted = todoService.deleteTodo("1");
        assertTrue(deleted);
        
        List<Todo> todos = todoService.getTodos();
        assertEquals(0, todos.size());
    }
    
    @Test
    void testDeleteNonExistentTodo() throws IOException {
        boolean deleted = todoService.deleteTodo("nonexistent");
        assertFalse(deleted);
    }
    
    @Test
    void testUpdateTodo() throws IOException {
        Todo todo = new Todo("1", "Test Todo", 60, "2025-12-31T10:00:00Z", 
                            "normal", "pending", "2025-01-01T10:00:00Z");
        todoService.addTodo(todo);
        
        Todo updates = new Todo();
        updates.setStatus("completed");
        
        Todo updated = todoService.updateTodo("1", updates);
        
        assertNotNull(updated);
        assertEquals("completed", updated.getStatus());
        assertEquals("Test Todo", updated.getTitle()); // Title should be unchanged
    }
    
    @Test
    void testUpdateNonExistentTodo() throws IOException {
        Todo updates = new Todo();
        updates.setStatus("completed");
        
        Todo updated = todoService.updateTodo("nonexistent", updates);
        assertNull(updated);
    }
    
    @Test
    void testLoadAndSaveTodos() throws IOException {
        Todo todo1 = new Todo("1", "Todo 1", 30, "2025-12-31T10:00:00Z", 
                             "high", "pending", "2025-01-01T10:00:00Z");
        Todo todo2 = new Todo("2", "Todo 2", 60, "2025-12-31T11:00:00Z", 
                             "normal", "pending", "2025-01-01T10:00:00Z");
        
        TodosData data = new TodosData();
        data.getTodos().add(todo1);
        data.getTodos().add(todo2);
        
        todoService.saveTodos(data);
        
        TodosData loaded = todoService.loadTodos();
        assertEquals(2, loaded.getTodos().size());
    }
}
