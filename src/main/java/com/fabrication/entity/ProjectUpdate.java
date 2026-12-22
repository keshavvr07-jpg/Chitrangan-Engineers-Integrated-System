package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "project_updates")
public class ProjectUpdate extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "project_id") private Project project;
    @Column(nullable = false, length = 1500) private String message;
    @Column(nullable = false) private int progressPercent;
    @Column(nullable = false) private boolean visibleToCustomer = true;
    @Column(nullable = false, length = 150) private String author;

    public Project getProject() { return project; } public void setProject(Project v) { project = v; }
    public String getMessage() { return message; } public void setMessage(String v) { message = v; }
    public int getProgressPercent() { return progressPercent; } public void setProgressPercent(int v) { progressPercent = v; }
    public boolean isVisibleToCustomer() { return visibleToCustomer; } public void setVisibleToCustomer(boolean v) { visibleToCustomer = v; }
    public String getAuthor() { return author; } public void setAuthor(String v) { author = v; }
}
