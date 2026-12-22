package com.fabrication.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Entity @Table(name = "projects", indexes = @Index(name = "idx_project_status", columnList = "status"))
public class Project extends BaseEntity {
    @Column(unique = true, length = 30) private String projectNo;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id") private AppUser customer;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "quotation_id", unique = true) private Quotation quotation;
    @Column(nullable = false, length = 150) private String title;
    @Column(nullable = false, length = 3000) private String description;
    @Column(nullable = false, length = 500) private String siteAddress;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private ProjectStatus status = ProjectStatus.PLANNED;
    private LocalDate startDate;
    private LocalDate expectedCompletion;
    private LocalDate actualCompletion;
    @Column(nullable = false) private int progressPercent;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal contractValue = BigDecimal.ZERO;
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("id ASC")
    private List<ProjectMilestone> milestones = new ArrayList<>();
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("id DESC")
    private List<ProjectUpdate> updates = new ArrayList<>();

    public String getProjectNo() { return projectNo; } public void setProjectNo(String v) { projectNo = v; }
    public AppUser getCustomer() { return customer; } public void setCustomer(AppUser v) { customer = v; }
    public Quotation getQuotation() { return quotation; } public void setQuotation(Quotation v) { quotation = v; }
    public String getTitle() { return title; } public void setTitle(String v) { title = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public String getSiteAddress() { return siteAddress; } public void setSiteAddress(String v) { siteAddress = v; }
    public ProjectStatus getStatus() { return status; } public void setStatus(ProjectStatus v) { status = v; }
    public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate v) { startDate = v; }
    public LocalDate getExpectedCompletion() { return expectedCompletion; } public void setExpectedCompletion(LocalDate v) { expectedCompletion = v; }
    public LocalDate getActualCompletion() { return actualCompletion; } public void setActualCompletion(LocalDate v) { actualCompletion = v; }
    public int getProgressPercent() { return progressPercent; } public void setProgressPercent(int v) { progressPercent = v; }
    public BigDecimal getContractValue() { return contractValue; } public void setContractValue(BigDecimal v) { contractValue = v; }
    public List<ProjectMilestone> getMilestones() { return milestones; }
    public List<ProjectUpdate> getUpdates() { return updates; }
}
