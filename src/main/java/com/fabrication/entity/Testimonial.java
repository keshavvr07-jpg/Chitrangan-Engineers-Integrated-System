package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "testimonials")
public class Testimonial extends BaseEntity {
    @Column(nullable = false, length = 120) private String authorName;
    @Column(length = 120) private String roleOrCompany;
    @Column(length = 150) private String projectOrPlace;
    @Column(nullable = false, length = 1500) private String quote;
    @Column(nullable = false) private int rating = 5;
    @Column(length = 120) private String photoName;
    @Column(nullable = false) private boolean published = true;
    @Column(nullable = false) private int sortOrder;

    public String getAuthorName() { return authorName; } public void setAuthorName(String v) { authorName = v; }
    public String getRoleOrCompany() { return roleOrCompany; } public void setRoleOrCompany(String v) { roleOrCompany = v; }
    public String getProjectOrPlace() { return projectOrPlace; } public void setProjectOrPlace(String v) { projectOrPlace = v; }
    public String getQuote() { return quote; } public void setQuote(String v) { quote = v; }
    public int getRating() { return rating; } public void setRating(int v) { rating = v; }
    public String getPhotoName() { return photoName; } public void setPhotoName(String v) { photoName = v; }
    public boolean isPublished() { return published; } public void setPublished(boolean v) { published = v; }
    public int getSortOrder() { return sortOrder; } public void setSortOrder(int v) { sortOrder = v; }
}
