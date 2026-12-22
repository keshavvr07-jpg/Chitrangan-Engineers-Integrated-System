package com.fabrication.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_conversations", indexes = {
    @Index(name = "idx_chat_conv_token", columnList = "session_token"),
    @Index(name = "idx_chat_conv_user", columnList = "user_id"),
    @Index(name = "idx_chat_conv_last", columnList = "last_message_at")
})
public class ChatConversation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_token", nullable = false, length = 80, unique = true)
    private String sessionToken;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Column(name = "user_email", length = 150)
    private String userEmail;

    @Column(name = "user_name", length = 120)
    private String userName;

    @Column(length = 180)
    private String title;

    @Column(length = 10, nullable = false)
    private String language = "en";

    @Column(name = "needs_human_support", nullable = false)
    private boolean needsHumanSupport = false;

    @Column(name = "flagged_unanswered", nullable = false)
    private boolean flaggedUnanswered = false;

    @Column(name = "message_count", nullable = false)
    private int messageCount = 0;

    @Column(name = "last_message_at", nullable = false)
    private LocalDateTime lastMessageAt = LocalDateTime.now();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }
    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public boolean isNeedsHumanSupport() { return needsHumanSupport; }
    public void setNeedsHumanSupport(boolean needsHumanSupport) { this.needsHumanSupport = needsHumanSupport; }
    public boolean isFlaggedUnanswered() { return flaggedUnanswered; }
    public void setFlaggedUnanswered(boolean flaggedUnanswered) { this.flaggedUnanswered = flaggedUnanswered; }
    public int getMessageCount() { return messageCount; }
    public void setMessageCount(int messageCount) { this.messageCount = messageCount; }
    public LocalDateTime getLastMessageAt() { return lastMessageAt; }
    public void setLastMessageAt(LocalDateTime lastMessageAt) { this.lastMessageAt = lastMessageAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
