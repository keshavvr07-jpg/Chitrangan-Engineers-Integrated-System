package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "service_categories")
public class ServiceCategory extends BaseEntity {
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, unique = true, length = 120) private String slug;
    @Column(length = 1000) private String description;
    @Column(length = 60) private String icon;
    @Column(nullable = false) private int sortOrder;
    @Column(nullable = false) private boolean active = true;

    public String getName() { return name; } public void setName(String v) { name = v; }
    public String getSlug() { return slug; } public void setSlug(String v) { slug = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public String getIcon() { return icon; } public void setIcon(String v) { icon = v; }
    public int getSortOrder() { return sortOrder; } public void setSortOrder(int v) { sortOrder = v; }
    public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
}
