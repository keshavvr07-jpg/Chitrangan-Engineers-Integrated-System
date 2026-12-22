package com.fabrication.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity @Table(name = "announcements")
public class Announcement extends BaseEntity {
    @Column(nullable = false, length = 180) private String title;
    @Column(nullable = false, length = 1000) private String message;
    @Column(length = 80) private String linkText;
    @Column(length = 300) private String linkUrl;
    @Column(nullable = false) private boolean active = true;
    private LocalDate startDate;
    private LocalDate endDate;

    public String getTitle() { return title; } public void setTitle(String v) { title = v; }
    public String getMessage() { return message; } public void setMessage(String v) { message = v; }
    public String getLinkText() { return linkText; } public void setLinkText(String v) { linkText = v; }
    public String getLinkUrl() { return linkUrl; } public void setLinkUrl(String v) { linkUrl = v; }
    public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
    public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate v) { startDate = v; }
    public LocalDate getEndDate() { return endDate; } public void setEndDate(LocalDate v) { endDate = v; }
}
