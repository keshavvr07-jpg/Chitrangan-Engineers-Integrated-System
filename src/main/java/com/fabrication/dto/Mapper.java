package com.fabrication.dto;

import com.fabrication.dto.Views.*;
import com.fabrication.entity.*;

import java.util.List;

/** Entity -> view conversion. Call inside a transaction (lazy relations are read here). */
public final class Mapper {
    public static final String DEFAULT_AVATAR_URL = "/images/default-avatar.svg";

    private Mapper() {}

    public static String avatarUrl(AppUser u) {
        if (u == null || u.getProfilePhotoName() == null || u.getProfilePhotoName().isBlank()) {
            return DEFAULT_AVATAR_URL;
        }
        return "/api/media/avatars/" + u.getId() + "?v=" + Math.abs(u.getProfilePhotoName().hashCode());
    }

    public static UserView user(AppUser u) {
        boolean hasPhoto = u.getProfilePhotoName() != null && !u.getProfilePhotoName().isBlank();
        return new UserView(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getCompanyName(), u.getAddress(),
                u.getRole().name(), u.isEnabled(), avatarUrl(u), hasPhoto,
                u.getDepartment(), u.getDesignation(), u.getSpecialization(), u.getGstNumber(),
                u.getContactPerson(), u.getCreatedAt());
    }

    public static ServiceView service(ServiceItem s) {
        ServiceCategory c = s.getCategory();
        return new ServiceView(s.getId(), c.getId(), c.getName(), c.getSlug(), s.getName(), s.getSlug(), s.getDescription(), s.isActive(), s.getSortOrder(), s.getImageUrl(), s.isFeatured());
    }

    public static CategoryView category(ServiceCategory c, List<ServiceView> services) {
        return new CategoryView(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.getIcon(), c.getSortOrder(), c.isActive(), services);
    }

    public static QuotationView quotation(Quotation q) {
        List<QuotationItemView> items = q.getItems().stream()
                .map(i -> new QuotationItemView(i.getId(), i.getCostType().name(), i.getDescription(), i.getQuantity(), i.getUnit(), i.getUnitRate(), i.getAmount()))
                .toList();
        Enquiry e = q.getEnquiry();
        return new QuotationView(q.getId(), q.getQuotationNo(), e.getId(), e.getEnquiryNo(), q.getRevisionNo(), q.getStatus().name(), q.isExpired(), items,
                q.getTransportation(), q.getInstallation(), q.getOtherCharges(), q.getDiscount(), q.getGstPercent(), q.getMaterialCost(),
                q.getLabourCost(), q.getSubtotal(), q.getGstAmount(), q.getTotal(), q.getValidUntil(), q.getTerms(), q.getCustomerComment(),
                q.getSentAt(), q.getDecidedAt(), q.getDecidedBy(), q.getOverrideReason(), q.getOverriddenBy(), q.getOverriddenAt(), q.getCreatedAt());
    }

    public static EnquirySummary enquirySummary(Enquiry e) {
        AppUser c = e.getCustomer();
        return new EnquirySummary(e.getId(), e.getEnquiryNo(), e.getTitle(), e.getServicesSnapshot(), e.getStatus().name(), e.getPriority().name(),
                c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), e.getFollowUpDate(), e.getCreatedAt());
    }

    /** adminView=false hides internal remarks from customers. */
    public static EnquiryDetail enquiryDetail(Enquiry e, List<Quotation> quotes, boolean adminView, Project project) {
        AppUser c = e.getCustomer();
        List<AttachmentView> files = e.getAttachments().stream()
                .map(a -> new AttachmentView(a.getId(), a.getOriginalName(), a.getContentType(), a.getSizeBytes())).toList();
        return new EnquiryDetail(e.getId(), e.getEnquiryNo(), e.getTitle(), e.getServicesSnapshot(), e.getStatus().name(), e.getPriority().name(),
                c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), e.getFollowUpDate(), e.getCreatedAt(), e.getDescription(), e.getSiteAddress(),
                adminView ? e.getAdminRemarks() : null, files, quotes.stream().map(Mapper::quotation).toList(),
                project == null ? null : project.getId(), project == null ? null : project.getProjectNo());
    }

    public static ProjectSummary projectSummary(Project p) {
        return new ProjectSummary(p.getId(), p.getProjectNo(), p.getTitle(), p.getStatus().name(), p.getProgressPercent(), p.getCustomer().getId(),
                p.getCustomer().getFullName(), p.getStartDate(), p.getExpectedCompletion(), p.getContractValue(), p.getCreatedAt());
    }

    /** adminView=false returns only the progress updates marked visible to the customer. */
    public static ProjectDetail projectDetail(Project p, boolean adminView) {
        Quotation q = p.getQuotation();
        Enquiry e = q.getEnquiry();
        List<MilestoneView> ms = p.getMilestones().stream()
                .map(m -> new MilestoneView(m.getId(), m.getTitle(), m.getDueDate(), m.isCompleted(), m.getCompletedAt())).toList();
        List<UpdateView> ups = p.getUpdates().stream().filter(u -> adminView || u.isVisibleToCustomer())
                .map(u -> new UpdateView(u.getId(), u.getMessage(), u.getProgressPercent(), u.getAuthor(), u.isVisibleToCustomer(), u.getCreatedAt())).toList();
        return new ProjectDetail(p.getId(), p.getProjectNo(), p.getTitle(), p.getDescription(), p.getSiteAddress(), p.getStatus().name(), p.getProgressPercent(),
                p.getCustomer().getId(), p.getCustomer().getFullName(), p.getStartDate(), p.getExpectedCompletion(), p.getActualCompletion(),
                p.getContractValue(), q.getId(), q.getQuotationNo(), e.getId(), e.getEnquiryNo(), ms, ups, p.getCreatedAt());
    }

    public static GalleryView gallery(GalleryItem g) {
        String url = g.getImageName() == null ? null : "/media/gallery/" + g.getImageName();
        List<String> extras = (g.getExtraImages() == null || g.getExtraImages().isBlank()) ? List.of()
                : java.util.Arrays.stream(g.getExtraImages().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new GalleryView(g.getId(), g.getTitle(), g.getCategory(), g.getDescription(), url, g.isPublished(), g.isFeatured(),
                g.getCompletionStatus(), g.getCompletionDate(), g.getSortOrder(), extras, g.getCreatedAt());
    }

    public static MessageView message(ContactMessage m) {
        return new MessageView(m.getId(), m.getName(), m.getEmail(), m.getPhone(), m.getMessage(), m.isSeen(), m.getCreatedAt());
    }

    public static ActivityView activity(ActivityLog a) {
        return new ActivityView(a.getId(), a.getActor(), a.getAction(), a.getEntityType(), a.getEntityId(), a.getDetails(), a.getCreatedAt());
    }
}
