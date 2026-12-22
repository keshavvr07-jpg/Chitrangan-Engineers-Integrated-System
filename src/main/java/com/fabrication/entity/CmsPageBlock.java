package com.fabrication.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Stores draft and published structured JSON content for CMS pages (e.g. homepage, about). */
@Entity @Table(name = "cms_page_blocks")
public class CmsPageBlock extends BaseEntity {
    @Column(nullable = false, unique = true, length = 60) private String blockKey;
    @Lob @Column(columnDefinition = "TEXT") private String draftJson;
    @Lob @Column(columnDefinition = "TEXT") private String publishedJson;
    @Column(length = 150) private String updatedBy;
    private LocalDateTime publishedAt;

    public String getBlockKey() { return blockKey; } public void setBlockKey(String v) { blockKey = v; }
    public String getDraftJson() { return draftJson; } public void setDraftJson(String v) { draftJson = v; }
    public String getPublishedJson() { return publishedJson; } public void setPublishedJson(String v) { publishedJson = v; }
    public String getUpdatedBy() { return updatedBy; } public void setUpdatedBy(String v) { updatedBy = v; }
    public LocalDateTime getPublishedAt() { return publishedAt; } public void setPublishedAt(LocalDateTime v) { publishedAt = v; }
}
