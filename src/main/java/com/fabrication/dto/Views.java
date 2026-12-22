package com.fabrication.dto;

import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Outgoing JSON shapes. Entities are never returned directly, so no password hash or lazy proxy can leak. */
public final class Views {
    private Views() {}

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <T> PageResponse<T> of(Page<T> p) {
            return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }

    public record UserView(Long id, String fullName, String email, String phone, String companyName, String address,
                           String role, boolean enabled, String profilePhotoUrl, boolean hasProfilePhoto,
                           String department, String designation, String specialization, String gstNumber,
                           String contactPerson, LocalDateTime createdAt) {}

    public record ServiceView(Long id, Long categoryId, String categoryName, String categorySlug, String name, String slug,
                              String description, boolean active, int sortOrder, String imageUrl, boolean featured) {}

    public record CategoryView(Long id, String name, String slug, String description, String icon, int sortOrder,
                               boolean active, List<ServiceView> services) {}

    public record AttachmentView(Long id, String originalName, String contentType, long sizeBytes) {}

    public record QuotationItemView(Long id, String costType, String description, BigDecimal quantity, String unit,
                                    BigDecimal unitRate, BigDecimal amount) {}

    public record QuotationView(Long id, String quotationNo, Long enquiryId, String enquiryNo, int revisionNo, String status,
                                boolean expired, List<QuotationItemView> items, BigDecimal transportation, BigDecimal installation,
                                BigDecimal otherCharges, BigDecimal discount, BigDecimal gstPercent, BigDecimal materialCost,
                                BigDecimal labourCost, BigDecimal subtotal, BigDecimal gstAmount, BigDecimal total,
                                LocalDate validUntil, String terms, String customerComment, LocalDateTime sentAt,
                                LocalDateTime decidedAt, String decidedBy, String overrideReason, String overriddenBy,
                                LocalDateTime overriddenAt, LocalDateTime createdAt) {}

    public record EnquirySummary(Long id, String enquiryNo, String title, String services, String status, String priority,
                                 Long customerId, String customerName, String customerEmail, String customerPhone,
                                 LocalDate followUpDate, LocalDateTime createdAt) {}

    public record EnquiryDetail(Long id, String enquiryNo, String title, String services, String status, String priority,
                                Long customerId, String customerName, String customerEmail, String customerPhone,
                                LocalDate followUpDate, LocalDateTime createdAt, String description, String siteAddress,
                                String adminRemarks, List<AttachmentView> attachments, List<QuotationView> quotations,
                                Long projectId, String projectNo) {}

    public record ProjectSummary(Long id, String projectNo, String title, String status, int progressPercent, Long customerId,
                                 String customerName, LocalDate startDate, LocalDate expectedCompletion,
                                 BigDecimal contractValue, LocalDateTime createdAt) {}

    public record MilestoneView(Long id, String title, LocalDate dueDate, boolean completed, LocalDateTime completedAt) {}

    public record UpdateView(Long id, String message, int progressPercent, String author, boolean visibleToCustomer,
                             LocalDateTime createdAt) {}

    public record ProjectDetail(Long id, String projectNo, String title, String description, String siteAddress, String status,
                                int progressPercent, Long customerId, String customerName, LocalDate startDate,
                                LocalDate expectedCompletion, LocalDate actualCompletion, BigDecimal contractValue,
                                Long quotationId, String quotationNo, Long enquiryId, String enquiryNo,
                                List<MilestoneView> milestones, List<UpdateView> updates, LocalDateTime createdAt) {}

    public record GalleryView(Long id, String title, String category, String description, String imageUrl, boolean published,
                              boolean featured, String completionStatus, LocalDate completionDate, int sortOrder, List<String> extraImages, LocalDateTime createdAt) {}

    public record MessageView(Long id, String name, String email, String phone, String message, boolean seen,
                              LocalDateTime createdAt) {}

    public record ActivityView(Long id, String actor, String action, String entityType, Long entityId, String details,
                               LocalDateTime createdAt) {}

    public record AdminDashboard(long customers, long enquiries, long newEnquiries, long activeProjects, long pendingQuotations,
                                 long approvedQuotations, long draftQuotations, long unreadMessages, List<ActivityView> recent) {}

    public record AwaitingQuote(Long quotationId, String quotationNo, Long enquiryId, String enquiryNo, String title,
                                BigDecimal total, LocalDate validUntil) {}

    public record CustomerDashboard(long enquiries, long awaitingDecision, long activeProjects, List<AwaitingQuote> awaiting) {}
}
