package com.fabrication.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "stock_transactions")
public class StockTransaction extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockTransactionType type;

    @Column(nullable = false, precision = 14, scale = 3) private BigDecimal quantity;
    @Column(nullable = false, precision = 14, scale = 3) private BigDecimal balanceAfter;
    @Column(length = 80) private String referenceNo;
    @Column(length = 500) private String notes;
    @Column(nullable = false, length = 150) private String performedBy;

    public Material getMaterial() { return material; } public void setMaterial(Material v) { material = v; }
    public StockTransactionType getType() { return type; } public void setType(StockTransactionType v) { type = v; }
    public BigDecimal getQuantity() { return quantity; } public void setQuantity(BigDecimal v) { quantity = v; }
    public BigDecimal getBalanceAfter() { return balanceAfter; } public void setBalanceAfter(BigDecimal v) { balanceAfter = v; }
    public String getReferenceNo() { return referenceNo; } public void setReferenceNo(String v) { referenceNo = v; }
    public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
    public String getPerformedBy() { return performedBy; } public void setPerformedBy(String v) { performedBy = v; }
}
