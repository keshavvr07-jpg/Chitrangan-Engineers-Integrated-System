package com.fabrication.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity @Table(name = "gallery_items")
public class GalleryItem extends BaseEntity {
    @Column(nullable = false, length = 150) private String title;
    @Column(nullable = false, length = 100) private String category;
    @Column(length = 2000) private String description;
    @Column(length = 100) private String imageName;
    @Column(nullable = false) private boolean published = true;
    @Column(nullable = false) private boolean featured;
    @Column(length = 40) private String completionStatus;
    private LocalDate completionDate;
    private Integer sortOrder;
    @Column(length = 2000) private String extraImages;

    public String getTitle() { return title; } public void setTitle(String v) { title = v; }
    public String getCategory() { return category; } public void setCategory(String v) { category = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public String getImageName() { return imageName; } public void setImageName(String v) { imageName = v; }
    public boolean isPublished() { return published; } public void setPublished(boolean v) { published = v; }
    public boolean isFeatured() { return featured; } public void setFeatured(boolean v) { featured = v; }
    public String getCompletionStatus() { return completionStatus; } public void setCompletionStatus(String v) { completionStatus = v; }
    public LocalDate getCompletionDate() { return completionDate; } public void setCompletionDate(LocalDate v) { completionDate = v; }
    public int getSortOrder() { return sortOrder == null ? 0 : sortOrder; } public void setSortOrder(Integer v) { sortOrder = v; }
    public String getExtraImages() { return extraImages; } public void setExtraImages(String v) { extraImages = v; }
}
