package com.fabrication.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Outgoing JSON views for Phases 2-5. */
public final class ExtendedViews {
    private ExtendedViews() {}

    // ---- Phase 2: Tasks & Role Dashboards ----

    public record TaskView(Long id, String taskNo, String title, String description,
                           Long assignedToId, String assignedToName, String assignedToPhotoUrl,
                           Long projectId, String projectNo, String projectTitle,
                           String priority, String status, LocalDate dueDate,
                           LocalDateTime completedAt, String workNotes, String assignedBy,
                           LocalDateTime createdAt) {}

    public record EmployeeDashboard(long totalTasks, long pendingTasks, long inProgressTasks,
                                    long completedTasks, long unreadNotifications,
                                    List<TaskView> activeTasks) {}

    public record SupplierDashboard(long totalPurchaseOrders, long pendingOrders, long receivedOrders,
                                    BigDecimal totalOrderValue, long unreadNotifications,
                                    List<PurchaseOrderView> recentOrders) {}

    // ---- Phase 3: Inventory & Purchasing ----

    public record MaterialView(Long id, String sku, String name, String category, String unit,
                               BigDecimal currentStock, BigDecimal reorderLevel, BigDecimal unitPrice,
                               boolean lowStock, Long supplierId, String supplierName,
                               String location, String description, boolean active,
                               LocalDateTime createdAt) {}

    public record StockTransactionView(Long id, Long materialId, String materialSku, String materialName,
                                       String type, BigDecimal quantity, BigDecimal balanceAfter,
                                       String referenceNo, String notes, String performedBy,
                                       LocalDateTime createdAt) {}

    public record InventorySummary(long totalMaterials, long lowStockCount, long openPurchaseOrders,
                                   BigDecimal totalStockValue, List<MaterialView> lowStockItems) {}

    public record PoItemView(Long id, Long materialId, String materialSku, String description,
                             BigDecimal quantity, String unit, BigDecimal unitPrice, BigDecimal amount) {}

    public record PurchaseOrderView(Long id, String poNo, Long supplierId, String supplierName,
                                    String supplierCompany, String status, LocalDate orderDate,
                                    LocalDate expectedDate, LocalDate receivedDate, BigDecimal totalAmount,
                                    String notes, String createdBy, List<PoItemView> items,
                                    LocalDateTime createdAt) {}

    // ---- Phase 4: Finance (Invoices & Payments) ----

    public record InvoiceItemView(Long id, String description, BigDecimal quantity, String unit,
                                  BigDecimal unitRate, BigDecimal amount) {}

    public record PaymentView(Long id, String paymentNo, Long invoiceId, String invoiceNo,
                              String customerName, BigDecimal amount, LocalDate paymentDate,
                              String method, String referenceNo, String notes, String recordedBy,
                              LocalDateTime createdAt) {}

    public record InvoiceView(Long id, String invoiceNo, Long customerId, String customerName,
                              String customerEmail, Long projectId, String projectNo,
                              Long quotationId, String quotationNo, LocalDate issueDate, LocalDate dueDate,
                              String status, BigDecimal subtotal, BigDecimal gstPercent, BigDecimal gstAmount,
                              BigDecimal totalAmount, BigDecimal paidAmount, BigDecimal balanceAmount,
                              String notes, String createdBy, List<InvoiceItemView> items,
                              List<PaymentView> payments, LocalDateTime createdAt) {}

    public record FinanceSummary(long totalInvoices, long unpaidInvoices, long paidInvoices,
                                 BigDecimal totalBilled, BigDecimal totalCollected, BigDecimal totalOutstanding) {}

    // ---- Phase 5: Notifications & Analytics ----

    public record NotificationView(Long id, String type, String title, String message,
                                   String link, boolean read, LocalDateTime createdAt) {}

    public record AdminAnalytics(long employees, long suppliers, long openTasks, long lowStockMaterials,
                                 long openPurchaseOrders, long totalInvoices,
                                 BigDecimal totalBilled, BigDecimal totalCollected, BigDecimal totalOutstanding,
                                 long unreadNotifications) {}
}
