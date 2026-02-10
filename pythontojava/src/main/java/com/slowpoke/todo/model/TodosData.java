package com.slowpoke.todo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Wrapper class for the todos.json file structure.
 * Matches the JSON format: {"todos": [...]}
 */
public class TodosData {
    /**
     * List of all todos
     */
    private List<Todo> todos = new ArrayList<>();
    
    // Constructors
    public TodosData() {
    }
    
    public TodosData(List<Todo> todos) {
        this.todos = todos;
    }
    
    // Getters and Setters
    public List<Todo> getTodos() {
        return todos;
    }
    
    public void setTodos(List<Todo> todos) {
        this.todos = todos;
    }
}
