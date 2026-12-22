package com.fabrication.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** DTOs for Admin Website Content Management System (Section 12 & 14). */
public final class CmsDtos {
    private CmsDtos() {}

    public record MediaAssetView(Long id, String url, String originalName, String contentType, long sizeBytes,
                                 String altText, String description, String sectionTag, String uploadedBy,
                                 LocalDateTime createdAt) {}

    public record MediaMetaRequest(@Size(max = 200) String altText,
                                   @Size(max = 500) String description,
                                   @Size(max = 60) String sectionTag) {}

    public record TestimonialView(Long id, String authorName, String roleOrCompany, String projectOrPlace,
                                  String quote, int rating, String photoUrl, boolean published, int sortOrder,
                                  LocalDateTime createdAt) {}

    public record TestimonialRequest(
            @NotBlank @Size(max = 120) String authorName,
            @Size(max = 120) String roleOrCompany,
            @Size(max = 150) String projectOrPlace,
            @NotBlank @Size(max = 1500) String quote,
            @Min(1) @Max(5) int rating,
            boolean published,
            int sortOrder) {}

    public record FaqView(Long id, String question, String answer, String category,
                          boolean published, int sortOrder, LocalDateTime createdAt) {}

    public record FaqRequest(
            @NotBlank @Size(max = 300) String question,
            @NotBlank @Size(max = 2500) String answer,
            @Size(max = 80) String category,
            boolean published,
            int sortOrder) {}

    public record AnnouncementView(Long id, String title, String message, String linkText, String linkUrl,
                                   boolean active, LocalDate startDate, LocalDate endDate, LocalDateTime createdAt) {}

    public record AnnouncementRequest(
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 1000) String message,
            @Size(max = 80) String linkText,
            @Size(max = 300) String linkUrl,
            boolean active,
            LocalDate startDate,
            LocalDate endDate) {}

    public record CmsBlockView(String blockKey, Map<String, Object> draft, Map<String, Object> published,
                               boolean hasUnpublishedChanges, String updatedBy, LocalDateTime publishedAt) {}

    public record PublicCmsPayload(
            Map<String, String> settings,
            Map<String, Object> homepage,
            Map<String, Object> about,
            List<TestimonialView> testimonials,
            List<FaqView> faqs,
            List<AnnouncementView> announcements,
            boolean previewMode) {}
}
