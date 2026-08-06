package com.carbon.app.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "task")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "task_type", nullable = false, length = 50)
    private String taskType;  // DAILY, CHALLENGE, SPECIAL

    // 修复：Double 改为 BigDecimal，保留 precision/scale（适配 DECIMAL 类型）
    @Column(name = "carbon_points", nullable = false, precision = 10, scale = 2)
    private BigDecimal carbonPoints;

    @Column(length = 20)
    private String status = "ACTIVE";  // ACTIVE, INACTIVE

    @Column(length = 20)
    private String difficulty;  // EASY, MEDIUM, HARD

    @Column(name = "estimated_time")
    private Integer estimatedTime;  // 分钟

    @Column(name = "max_completions")
    private Integer maxCompletions = 1;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    // 构造函数（同步修改参数类型）
    public Task() {}

    public Task(String title, String taskType, BigDecimal carbonPoints) {
        this.title = title;
        this.taskType = taskType;
        this.carbonPoints = carbonPoints;
    }

    // Getters and Setters（同步修改返回值/参数类型）
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }

    public BigDecimal getCarbonPoints() { return carbonPoints; }
    public void setCarbonPoints(BigDecimal carbonPoints) { this.carbonPoints = carbonPoints; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public Integer getEstimatedTime() { return estimatedTime; }
    public void setEstimatedTime(Integer estimatedTime) { this.estimatedTime = estimatedTime; }

    public Integer getMaxCompletions() { return maxCompletions; }
    public void setMaxCompletions(Integer maxCompletions) { this.maxCompletions = maxCompletions; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    // 枚举类保持不变
    public enum TaskType {
        DAILY("日常任务"),
        CHALLENGE("挑战任务"),
        SPECIAL("特殊任务");

        private final String description;

        TaskType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum Difficulty {
        EASY("简单"),
        MEDIUM("中等"),
        HARD("困难");

        private final String description;

        Difficulty(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}