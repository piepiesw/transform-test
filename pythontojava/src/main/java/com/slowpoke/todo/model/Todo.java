package com.slowpoke.todo.model;

/**
 * Todo entity representing a task with deadline, priority, and status.
 * Fields match the JSON structure from the Python Flask application.
 */
public class Todo {
    /**
     * Unique identifier for the todo (timestamp-based)
     */
    private String id;
    
    /**
     * Title/description of the todo
     */
    private String title;
    
    /**
     * Duration in minutes (15, 30, 60, 120, 180)
     */
    private Integer duration;
    
    /**
     * Deadline in ISO-8601 format (e.g., "2024-01-15T10:00:00Z")
     */
    private String deadline;
    
    /**
     * Priority level: urgent, high, normal, low
     */
    private String priority;
    
    /**
     * Status: pending, scheduled, completed
     */
    private String status;
    
    /**
     * Creation timestamp in ISO-8601 format
     */
    private String createdAt;
    
    // Constructors
    public Todo() {
    }
    
    public Todo(String id, String title, Integer duration, String deadline, 
                String priority, String status, String createdAt) {
        this.id = id;
        this.title = title;
        this.duration = duration;
        this.deadline = deadline;
        this.priority = priority;
        this.status = status;
        this.createdAt = createdAt;
    }
    
    // Getters and Setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getTitle() {
        return title;
    }
    
    public void setTitle(String title) {
        this.title = title;
    }
    
    public Integer getDuration() {
        return duration;
    }
    
    public void setDuration(Integer duration) {
        this.duration = duration;
    }
    
    public String getDeadline() {
        return deadline;
    }
    
    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }
    
    public String getPriority() {
        return priority;
    }
    
    public void setPriority(String priority) {
        this.priority = priority;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public String getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
    
    @Override
    public String toString() {
        return "Todo{" +
                "id='" + id + '\'' +
                ", title='" + title + '\'' +
                ", duration=" + duration +
                ", deadline='" + deadline + '\'' +
                ", priority='" + priority + '\'' +
                ", status='" + status + '\'' +
                ", createdAt='" + createdAt + '\'' +
                '}';
    }
}
