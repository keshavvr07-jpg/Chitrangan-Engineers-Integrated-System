package com.fabrication.entity;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "employee_tasks")
public class EmployeeTask extends BaseEntity {
    @Column(nullable = false, unique = true, length = 30) private String taskNo;
    @Column(nullable = false, length = 150) private String title;
    @Column(length = 2000) private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assigned_to_id", nullable = false)
    private AppUser assignedTo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private Priority priority = Priority.NORMAL;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private TaskStatus status = TaskStatus.PENDING;
    private LocalDate dueDate;
    private LocalDateTime completedAt;
    @Column(length = 2000) private String workNotes;
    @Column(length = 150) private String assignedBy;

    public String getTaskNo() { return taskNo; } public void setTaskNo(String v) { taskNo = v; }
    public String getTitle() { return title; } public void setTitle(String v) { title = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public AppUser getAssignedTo() { return assignedTo; } public void setAssignedTo(AppUser v) { assignedTo = v; }
    public Project getProject() { return project; } public void setProject(Project v) { project = v; }
    public Priority getPriority() { return priority; } public void setPriority(Priority v) { priority = v; }
    public TaskStatus getStatus() { return status; } public void setStatus(TaskStatus v) { status = v; }
    public LocalDate getDueDate() { return dueDate; } public void setDueDate(LocalDate v) { dueDate = v; }
    public LocalDateTime getCompletedAt() { return completedAt; } public void setCompletedAt(LocalDateTime v) { completedAt = v; }
    public String getWorkNotes() { return workNotes; } public void setWorkNotes(String v) { workNotes = v; }
    public String getAssignedBy() { return assignedBy; } public void setAssignedBy(String v) { assignedBy = v; }
}
