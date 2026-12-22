package com.fabrication.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder extends BaseEntity {
    @Column(nullable = false, unique = true, length = 30) private String poNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private AppUser supplier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

    @Column(nullable = false) private LocalDate orderDate = LocalDate.now();
    private LocalDate expectedDate;
    private LocalDate receivedDate;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal totalAmount = BigDecimal.ZERO;
    @Column(length = 1000) private String notes;
    @Column(length = 150) private String createdBy;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseOrderItem> items = new ArrayList<>();

    public void addItem(PurchaseOrderItem item) {
        item.setPurchaseOrder(this);
        items.add(item);
    }

    public String getPoNo() { return poNo; } public void setPoNo(String v) { poNo = v; }
    public AppUser getSupplier() { return supplier; } public void setSupplier(AppUser v) { supplier = v; }
    public PurchaseOrderStatus getStatus() { return status; } public void setStatus(PurchaseOrderStatus v) { status = v; }
    public LocalDate getOrderDate() { return orderDate; } public void setOrderDate(LocalDate v) { orderDate = v; }
    public LocalDate getExpectedDate() { return expectedDate; } public void setExpectedDate(LocalDate v) { expectedDate = v; }
    public LocalDate getReceivedDate() { return receivedDate; } public void setReceivedDate(LocalDate v) { receivedDate = v; }
    public BigDecimal getTotalAmount() { return totalAmount; } public void setTotalAmount(BigDecimal v) { totalAmount = v; }
    public String getNotes() { return notes; } public void setNotes(String v) { notes = v; }
    public String getCreatedBy() { return createdBy; } public void setCreatedBy(String v) { createdBy = v; }
    public List<PurchaseOrderItem> getItems() { return items; }
}
