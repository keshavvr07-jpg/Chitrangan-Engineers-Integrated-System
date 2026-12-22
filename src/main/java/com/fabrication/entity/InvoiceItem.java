package com.fabrication.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "invoice_items")
public class InvoiceItem extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false, length = 300) private String description;
    @Column(nullable = false, precision = 14, scale = 3) private BigDecimal quantity;
    @Column(length = 30) private String unit;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal unitRate;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal amount;

    public Invoice getInvoice() { return invoice; } public void setInvoice(Invoice v) { invoice = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public BigDecimal getQuantity() { return quantity; } public void setQuantity(BigDecimal v) { quantity = v; }
    public String getUnit() { return unit; } public void setUnit(String v) { unit = v; }
    public BigDecimal getUnitRate() { return unitRate; } public void setUnitRate(BigDecimal v) { unitRate = v; }
    public BigDecimal getAmount() { return amount; } public void setAmount(BigDecimal v) { amount = v; }
}
