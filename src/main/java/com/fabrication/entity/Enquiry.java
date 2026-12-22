package com.fabrication.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.*;

@Entity @Table(name = "enquiries", indexes = @Index(name = "idx_enquiry_status", columnList = "status"))
public class Enquiry extends BaseEntity {
    @Column(unique = true, length = 30) private String enquiryNo;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id") private AppUser customer;
    @ManyToMany @JoinTable(name = "enquiry_services", joinColumns = @JoinColumn(name = "enquiry_id"), inverseJoinColumns = @JoinColumn(name = "service_id"))
    private Set<ServiceItem> services = new LinkedHashSet<>();
    /** Text copy of the chosen services so history stays correct if the catalogue is edited later. */
    @Column(nullable = false, length = 1000) private String servicesSnapshot;
    @Column(nullable = false, length = 150) private String title;
    @Column(nullable = false, length = 3000) private String description;
    @Column(nullable = false, length = 500) private String siteAddress;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Priority priority = Priority.NORMAL;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25) private EnquiryStatus status = EnquiryStatus.NEW;
    @Column(length = 2000) private String adminRemarks;
    private LocalDate followUpDate;
    @OneToMany(mappedBy = "enquiry", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("id ASC")
    private List<EnquiryAttachment> attachments = new ArrayList<>();

    public String getEnquiryNo() { return enquiryNo; } public void setEnquiryNo(String v) { enquiryNo = v; }
    public AppUser getCustomer() { return customer; } public void setCustomer(AppUser v) { customer = v; }
    public Set<ServiceItem> getServices() { return services; }
    public String getServicesSnapshot() { return servicesSnapshot; } public void setServicesSnapshot(String v) { servicesSnapshot = v; }
    public String getTitle() { return title; } public void setTitle(String v) { title = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public String getSiteAddress() { return siteAddress; } public void setSiteAddress(String v) { siteAddress = v; }
    public Priority getPriority() { return priority; } public void setPriority(Priority v) { priority = v; }
    public EnquiryStatus getStatus() { return status; } public void setStatus(EnquiryStatus v) { status = v; }
    public String getAdminRemarks() { return adminRemarks; } public void setAdminRemarks(String v) { adminRemarks = v; }
    public LocalDate getFollowUpDate() { return followUpDate; } public void setFollowUpDate(LocalDate v) { followUpDate = v; }
    public List<EnquiryAttachment> getAttachments() { return attachments; }
}
