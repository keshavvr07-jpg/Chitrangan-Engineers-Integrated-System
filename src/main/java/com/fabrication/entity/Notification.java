package com.fabrication.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private AppUser recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type = NotificationType.GENERAL;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 600)
    private String message;

    @Column(length = 250)
    private String link;

    @Column(name = "is_read", nullable = false)
    private boolean readFlag = false;

    public AppUser getRecipient() { return recipient; } public void setRecipient(AppUser v) { recipient = v; }
    public NotificationType getType() { return type; } public void setType(NotificationType v) { type = v; }
    public String getTitle() { return title; } public void setTitle(String v) { title = v; }
    public String getMessage() { return message; } public void setMessage(String v) { message = v; }
    public String getLink() { return link; } public void setLink(String v) { link = v; }
    public boolean isReadFlag() { return readFlag; } public void setReadFlag(boolean v) { readFlag = v; }
}
