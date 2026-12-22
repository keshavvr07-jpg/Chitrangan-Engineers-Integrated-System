package com.fabrication.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {
    @Column(nullable = false, unique = true, length = 30) private String paymentNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;
    @Column(nullable = false) private LocalDate paymentDate = LocalDate.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod method = PaymentMethod.BANK_TRANSFER;

    @Column(length = 100) private String referenceNo;
    @Column(length = 500) private String notes;
    @Column(nullable = false, length = 150) private String recordedBy;

    public String getPaymentNo() { return paymentNo; } public void setPaymentNo(String v) { paymentNo = v; }
    public Invoice getInvoice() { return invoice; } public void setInvoice(Invoice v) { invoice = v; }
    public BigDecimal getAmount() { return amount; } public void setAmount(BigDecimal v) { amount = v; }
    public LocalDate getPaymentDate() { return paymentDate; } public void setPaymentDate(LocalDate v) { paymentDate = v; }
    public PaymentMethod getMethod() { return method; } public void setMethod(PaymentMethod v) { method = v; }
    public String getReferenceNo() { return referenceNo; } public void setReferenceNo(String v) { referenceNo = v; }
    public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
    public String getRecordedBy() { return recordedBy; } public void setRecordedBy(String v) { recordedBy = v; }
}
