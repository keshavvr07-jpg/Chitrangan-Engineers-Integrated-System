package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "activity_logs")
public class ActivityLog extends BaseEntity {
    @Column(nullable = false, length = 150) private String actor;
    @Column(nullable = false, length = 60) private String action;
    @Column(length = 60) private String entityType;
    private Long entityId;
    @Column(length = 1000) private String details;

    public String getActor() { return actor; } public void setActor(String v) { actor = v; }
    public String getAction() { return action; } public void setAction(String v) { action = v; }
    public String getEntityType() { return entityType; } public void setEntityType(String v) { entityType = v; }
    public Long getEntityId() { return entityId; } public void setEntityId(Long v) { entityId = v; }
    public String getDetails() { return details; } public void setDetails(String v) { details = v; }
}
