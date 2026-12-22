package com.fabrication.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** One row per revision. Sent/decided revisions are never edited; changes create a new revision. */
@Entity @Table(name = "quotations")
public class Quotation extends BaseEntity {
    @Column(nullable = false, length = 40) private String quotationNo;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "enquiry_id") private Enquiry enquiry;
    @Column(nullable = false) private int revisionNo;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25) private QuotationStatus status = QuotationStatus.DRAFT;
    @OneToMany(mappedBy = "quotation", cascade = CascadeType.ALL, orphanRemoval = true) @OrderBy("id ASC")
    private List<QuotationItem> items = new ArrayList<>();
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal transportation = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal installation = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal otherCharges = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal discount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal gstPercent = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal materialCost = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal labourCost = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal gstAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal total = BigDecimal.ZERO;
    private LocalDate validUntil;
    @Column(length = 2000) private String terms;
    @Column(length = 1000) private String customerComment;
    private LocalDateTime sentAt;
    private LocalDateTime decidedAt;
    @Column(length = 150) private String decidedBy;
    @Column(length = 500) private String overrideReason;
    @Column(length = 150) private String overriddenBy;
    private LocalDateTime overriddenAt;

    public String getQuotationNo() { return quotationNo; } public void setQuotationNo(String v) { quotationNo = v; }
    public Enquiry getEnquiry() { return enquiry; } public void setEnquiry(Enquiry v) { enquiry = v; }
    public int getRevisionNo() { return revisionNo; } public void setRevisionNo(int v) { revisionNo = v; }
    public QuotationStatus getStatus() { return status; } public void setStatus(QuotationStatus v) { status = v; }
    public List<QuotationItem> getItems() { return items; }
    public BigDecimal getTransportation() { return transportation; } public void setTransportation(BigDecimal v) { transportation = v; }
    public BigDecimal getInstallation() { return installation; } public void setInstallation(BigDecimal v) { installation = v; }
    public BigDecimal getOtherCharges() { return otherCharges; } public void setOtherCharges(BigDecimal v) { otherCharges = v; }
    public BigDecimal getDiscount() { return discount; } public void setDiscount(BigDecimal v) { discount = v; }
    public BigDecimal getGstPercent() { return gstPercent; } public void setGstPercent(BigDecimal v) { gstPercent = v; }
    public BigDecimal getMaterialCost() { return materialCost; } public void setMaterialCost(BigDecimal v) { materialCost = v; }
    public BigDecimal getLabourCost() { return labourCost; } public void setLabourCost(BigDecimal v) { labourCost = v; }
    public BigDecimal getSubtotal() { return subtotal; } public void setSubtotal(BigDecimal v) { subtotal = v; }
    public BigDecimal getGstAmount() { return gstAmount; } public void setGstAmount(BigDecimal v) { gstAmount = v; }
    public BigDecimal getTotal() { return total; } public void setTotal(BigDecimal v) { total = v; }
    public LocalDate getValidUntil() { return validUntil; } public void setValidUntil(LocalDate v) { validUntil = v; }
    public String getTerms() { return terms; } public void setTerms(String v) { terms = v; }
    public String getCustomerComment() { return customerComment; } public void setCustomerComment(String v) { customerComment = v; }
    public LocalDateTime getSentAt() { return sentAt; } public void setSentAt(LocalDateTime v) { sentAt = v; }
    public LocalDateTime getDecidedAt() { return decidedAt; } public void setDecidedAt(LocalDateTime v) { decidedAt = v; }
    public String getDecidedBy() { return decidedBy; } public void setDecidedBy(String v) { decidedBy = v; }
    public String getOverrideReason() { return overrideReason; } public void setOverrideReason(String v) { overrideReason = v; }
    public String getOverriddenBy() { return overriddenBy; } public void setOverriddenBy(String v) { overriddenBy = v; }
    public LocalDateTime getOverriddenAt() { return overriddenAt; } public void setOverriddenAt(LocalDateTime v) { overriddenAt = v; }

    /** A sent quotation past its validity date can no longer be accepted until renewed (new revision). */
    public boolean isExpired() { return status == QuotationStatus.SENT && validUntil != null && validUntil.isBefore(LocalDate.now()); }
}
