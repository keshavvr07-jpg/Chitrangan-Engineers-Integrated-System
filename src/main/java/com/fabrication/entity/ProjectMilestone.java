package com.fabrication.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity @Table(name = "project_milestones")
public class ProjectMilestone extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "project_id") private Project project;
    @Column(nullable = false, length = 150) private String title;
    private LocalDate dueDate;
    @Column(nullable = false) private boolean completed;
    private LocalDateTime completedAt;

    public Project getProject() { return project; } public void setProject(Project v) { project = v; }
    public String getTitle() { return title; } public void setTitle(String v) { title = v; }
    public LocalDate getDueDate() { return dueDate; } public void setDueDate(LocalDate v) { dueDate = v; }
    public boolean isCompleted() { return completed; } public void setCompleted(boolean v) { completed = v; }
    public LocalDateTime getCompletedAt() { return completedAt; } public void setCompletedAt(LocalDateTime v) { completedAt = v; }
}
