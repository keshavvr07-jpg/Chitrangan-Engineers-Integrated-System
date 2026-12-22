package com.fabrication.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "invoices")
public class Invoice extends BaseEntity {
    @Column(nullable = false, unique = true, length = 30) private String invoiceNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private AppUser customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quotation_id")
    private Quotation quotation;

    @Column(nullable = false) private LocalDate issueDate = LocalDate.now();
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status = InvoiceStatus.UNPAID;

    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(nullable = false, precision = 5, scale = 2) private BigDecimal gstPercent = new BigDecimal("18.00");
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal gstAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal totalAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal paidAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal balanceAmount = BigDecimal.ZERO;
    @Column(length = 1500) private String notes;
    @Column(length = 150) private String createdBy;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("paymentDate DESC, createdAt DESC")
    private List<Payment> payments = new ArrayList<>();

    public void addItem(InvoiceItem item) {
        item.setInvoice(this);
        items.add(item);
    }

    public String getInvoiceNo() { return invoiceNo; } public void setInvoiceNo(String v) { invoiceNo = v; }
    public AppUser getCustomer() { return customer; } public void setCustomer(AppUser v) { customer = v; }
    public Project getProject() { return project; } public void setProject(Project v) { project = v; }
    public Quotation getQuotation() { return quotation; } public void setQuotation(Quotation v) { quotation = v; }
    public LocalDate getIssueDate() { return issueDate; } public void setIssueDate(LocalDate v) { issueDate = v; }
    public LocalDate getDueDate() { return dueDate; } public void setDueDate(LocalDate v) { dueDate = v; }
    public InvoiceStatus getStatus() { return status; } public void setStatus(InvoiceStatus v) { status = v; }
    public BigDecimal getSubtotal() { return subtotal; } public void setSubtotal(BigDecimal v) { subtotal = v; }
    public BigDecimal getGstPercent() { return gstPercent; } public void setGstPercent(BigDecimal v) { gstPercent = v; }
    public BigDecimal getGstAmount() { return gstAmount; } public void setGstAmount(BigDecimal v) { gstAmount = v; }
    public BigDecimal getTotalAmount() { return totalAmount; } public void setTotalAmount(BigDecimal v) { totalAmount = v; }
    public BigDecimal getPaidAmount() { return paidAmount; } public void setPaidAmount(BigDecimal v) { paidAmount = v; }
    public BigDecimal getBalanceAmount() { return balanceAmount; } public void setBalanceAmount(BigDecimal v) { balanceAmount = v; }
    public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
    public String getCreatedBy() { return createdBy; } public void setCreatedBy(String v) { createdBy = v; }
    public List<InvoiceItem> getItems() { return items; }
    public List<Payment> getPayments() { return payments; }
}
