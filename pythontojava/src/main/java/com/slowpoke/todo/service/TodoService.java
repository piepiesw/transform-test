package com.slowpoke.todo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.slowpoke.todo.model.Todo;
import com.slowpoke.todo.model.TodosData;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * Service for managing Todo persistence to JSON file storage.
 * Provides thread-safe operations for reading and writing todos.json file.
 */
@Service
public class TodoService {
    private static final Logger logger = LoggerFactory.getLogger(TodoService.class);
    
    private final ObjectMapper objectMapper;
    private final Path todosFile;
    private final ReentrantLock lock = new ReentrantLock();
    
    public TodoService(
            ObjectMapper objectMapper,
            @Value("${app.todos.file:todos.json}") String todosFileName) {
        this.objectMapper = objectMapper;
        this.todosFile = Paths.get(todosFileName);
    }
    
    /**
     * Initialize todos file if it doesn't exist.
     * Creates empty {"todos": []} structure.
     */
    @PostConstruct
    public void init() {
        lock.lock();
        try {
            if (!Files.exists(todosFile)) {
                logger.info("Initializing todos file: {}", todosFile);
                TodosData emptyData = new TodosData();
                saveTodos(emptyData);
            }
        } catch (IOException e) {
            logger.error("Failed to initialize todos file", e);
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Load todos from JSON file.
     * 
     * @return TodosData containing list of todos
     * @throws IOException if file read fails
     */
    public TodosData loadTodos() throws IOException {
        lock.lock();
        try {
            if (!Files.exists(todosFile)) {
                return new TodosData();
            }
            String json = Files.readString(todosFile);
            return objectMapper.readValue(json, TodosData.class);
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Save todos to JSON file.
     * 
     * @param todosData data to save
     * @throws IOException if file write fails
     */
    public void saveTodos(TodosData todosData) throws IOException {
        lock.lock();
        try {
            String json = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(todosData);
            Files.writeString(todosFile, json, 
                    StandardOpenOption.CREATE, 
                    StandardOpenOption.TRUNCATE_EXISTING);
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Get all todos.
     * 
     * @return list of todos
     * @throws IOException if file read fails
     */
    public List<Todo> getTodos() throws IOException {
        return loadTodos().getTodos();
    }
    
    /**
     * Add a new todo.
     * 
     * @param todo todo to add
     * @return the added todo
     * @throws IOException if file operations fail
     */
    public Todo addTodo(Todo todo) throws IOException {
        lock.lock();
        try {
            TodosData data = loadTodos();
            data.getTodos().add(todo);
            saveTodos(data);
            return todo;
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Delete a todo by ID.
     * 
     * @param id todo ID to delete
     * @return true if deleted, false if not found
     * @throws IOException if file operations fail
     */
    public boolean deleteTodo(String id) throws IOException {
        lock.lock();
        try {
            TodosData data = loadTodos();
            List<Todo> originalTodos = data.getTodos();
            int originalSize = originalTodos.size();
            
            List<Todo> filteredTodos = originalTodos.stream()
                    .filter(todo -> !todo.getId().equals(id))
                    .collect(Collectors.toList());
            
            if (filteredTodos.size() == originalSize) {
                return false; // No todo was deleted
            }
            
            data.setTodos(filteredTodos);
            saveTodos(data);
            return true;
        } finally {
            lock.unlock();
        }
    }
    
    /**
     * Update a todo by ID.
     * 
     * @param id todo ID to update
     * @param updates partial todo data with fields to update
     * @return updated todo, or null if not found
     * @throws IOException if file operations fail
     */
    public Todo updateTodo(String id, Todo updates) throws IOException {
        lock.lock();
        try {
            TodosData data = loadTodos();
            List<Todo> todos = data.getTodos();
            
            for (int i = 0; i < todos.size(); i++) {
                Todo todo = todos.get(i);
                if (todo.getId().equals(id)) {
                    // Apply updates to existing todo
                    if (updates.getTitle() != null) {
                        todo.setTitle(updates.getTitle());
                    }
                    if (updates.getDuration() != null) {
                        todo.setDuration(updates.getDuration());
                    }
                    if (updates.getDeadline() != null) {
                        todo.setDeadline(updates.getDeadline());
                    }
                    if (updates.getPriority() != null) {
                        todo.setPriority(updates.getPriority());
                    }
                    if (updates.getStatus() != null) {
                        todo.setStatus(updates.getStatus());
                    }
                    if (updates.getCreatedAt() != null) {
                        todo.setCreatedAt(updates.getCreatedAt());
                    }
                    
                    saveTodos(data);
                    return todo;
                }
            }
            
            return null; // Todo not found
        } finally {
            lock.unlock();
        }
    }
}
