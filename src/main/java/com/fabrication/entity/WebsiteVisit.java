package com.fabrication.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "website_visits", indexes = {
        @Index(name = "idx_visits_time", columnList = "visitedAt")
})
public class WebsiteVisit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 150) private String pagePath;
    @Column(nullable = false, length = 64) private String visitorHash;
    @Column(nullable = false) private LocalDateTime visitedAt = LocalDateTime.now();

    public Long getId() { return id; }
    public String getPagePath() { return pagePath; } public void setPagePath(String v) { pagePath = v; }
    public String getVisitorHash() { return visitorHash; } public void setVisitorHash(String v) { visitorHash = v; }
    public LocalDateTime getVisitedAt() { return visitedAt; } public void setVisitedAt(LocalDateTime v) { visitedAt = v; }
}
