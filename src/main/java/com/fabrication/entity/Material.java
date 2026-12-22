package com.fabrication.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "materials")
public class Material extends BaseEntity {
    @Column(nullable = false, unique = true, length = 40) private String sku;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, length = 80) private String category;
    @Column(nullable = false, length = 30) private String unit;
    @Column(nullable = false, precision = 14, scale = 3) private BigDecimal currentStock = BigDecimal.ZERO;
    @Column(nullable = false, precision = 14, scale = 3) private BigDecimal reorderLevel = BigDecimal.ZERO;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal unitPrice = BigDecimal.ZERO;
    @Column(length = 120) private String location;
    @Column(length = 500) private String description;
    @Column(nullable = false) private boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private AppUser supplier;

    public boolean isLowStock() {
        return active && currentStock.compareTo(reorderLevel) <= 0;
    }

    public String getSku() { return sku; } public void setSku(String v) { sku = v; }
    public String getName() { return name; } public void setName(String v) { name = v; }
    public String getCategory() { return category; } public void setCategory(String v) { category = v; }
    public String getUnit() { return unit; } public void setUnit(String v) { unit = v; }
    public BigDecimal getCurrentStock() { return currentStock; } public void setCurrentStock(BigDecimal v) { currentStock = v; }
    public BigDecimal getReorderLevel() { return reorderLevel; } public void setReorderLevel(BigDecimal v) { reorderLevel = v; }
    public BigDecimal getUnitPrice() { return unitPrice; } public void setUnitPrice(BigDecimal v) { unitPrice = v; }
    public String getLocation() { return location; } public void setLocation(String v) { location = v; }
    public String getDescription() { return description; } public void setDescription(String v) { description = v; }
    public boolean isActive() { return active; } public void setActive(boolean v) { active = v; }
    public AppUser getSupplier() { return supplier; } public void setSupplier(AppUser v) { supplier = v; }
}
