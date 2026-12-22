package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "media_assets")
public class MediaAsset extends BaseEntity {
    @Column(nullable = false, unique = true, length = 120) private String storedName;
    @Column(nullable = false, length = 200) private String originalName;
    @Column(nullable = false, length = 60) private String contentType;
    @Column(nullable = false) private long sizeBytes;
    @Column(length = 200) private String altText;
    @Column(length = 500) private String description;
    @Column(length = 60) private String sectionTag;
    @Column(length = 150) private String uploadedBy;

    public String getStoredName() { return storedName; } public void setStoredName(String v) { storedName = v; }
    public String getOriginalName() { return originalName; } public void setOriginalName(String v) { originalName = v; }
    public String getContentType() { return contentType; } public void setContentType(String v) { contentType = v; }
    public long getSizeBytes() { return sizeBytes; } public void setSizeBytes(long v) { sizeBytes = v; }
    public String getAltText() { return altText; } public void setAltText(String v) { altText = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public String getSectionTag() { return sectionTag; } public void setSectionTag(String v) { sectionTag = v; }
    public String getUploadedBy() { return uploadedBy; } public void setUploadedBy(String v) { uploadedBy = v; }
}
