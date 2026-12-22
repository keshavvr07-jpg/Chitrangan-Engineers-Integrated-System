package com.fabrication.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name = "quotation_items")
public class QuotationItem extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "quotation_id") private Quotation quotation;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private CostType costType = CostType.MATERIAL;
    @Column(nullable = false, length = 300) private String description;
    @Column(nullable = false, precision = 12, scale = 3) private BigDecimal quantity = BigDecimal.ONE;
    @Column(length = 30) private String unit;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal unitRate = BigDecimal.ZERO;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount = BigDecimal.ZERO;

    public Quotation getQuotation() { return quotation; } public void setQuotation(Quotation v) { quotation = v; }
    public CostType getCostType() { return costType; } public void setCostType(CostType v) { costType = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public BigDecimal getQuantity() { return quantity; } public void setQuantity(BigDecimal v) { quantity = v; }
    public String getUnit() { return unit; } public void setUnit(String v) { unit = v; }
    public BigDecimal getUnitRate() { return unitRate; } public void setUnitRate(BigDecimal v) { unitRate = v; }
    public BigDecimal getAmount() { return amount; } public void setAmount(BigDecimal v) { amount = v; }
}
