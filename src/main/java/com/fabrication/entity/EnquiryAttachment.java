package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "enquiry_attachments")
public class EnquiryAttachment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "enquiry_id") private Enquiry enquiry;
    @Column(nullable = false, length = 255) private String originalName;
    @Column(nullable = false, length = 100) private String storedName;
    @Column(nullable = false, length = 100) private String contentType;
    @Column(nullable = false) private long sizeBytes;

    public Enquiry getEnquiry() { return enquiry; } public void setEnquiry(Enquiry v) { enquiry = v; }
    public String getOriginalName() { return originalName; } public void setOriginalName(String v) { originalName = v; }
    public String getStoredName() { return storedName; } public void setStoredName(String v) { storedName = v; }
    public String getContentType() { return contentType; } public void setContentType(String v) { contentType = v; }
    public long getSizeBytes() { return sizeBytes; } public void setSizeBytes(long v) { sizeBytes = v; }
}
