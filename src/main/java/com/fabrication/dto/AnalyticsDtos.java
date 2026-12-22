package com.fabrication.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Outgoing JSON views for Advanced Admin Analytics (Section 11) and Global Search (Section 13). */
public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record MetricDelta(BigDecimal current, BigDecimal previous, Double changePercent) {}

    public record MonthlySeriesPoint(String label, BigDecimal revenue, BigDecimal collected,
                                     long quotations, long enquiries, long newCustomers, long visits) {}

    public record EmployeeTaskStat(Long employeeId, String name, String profilePhotoUrl,
                                   long totalTasks, long completedTasks, int completionPercent) {}

    public record StockLevelStat(Long materialId, String sku, String name, String unit,
                                 BigDecimal currentStock, BigDecimal reorderLevel, boolean lowStock) {}

    public record DetailedAnalytics(
            String range,
            LocalDate fromDate,
            LocalDate toDate,
            LocalDate prevFromDate,
            LocalDate prevToDate,
            // Totals (overall)
            long totalCustomers,
            long totalEmployees,
            long totalSuppliers,
            long totalMaterials,
            long lowStockMaterials,
            long totalPurchaseOrders,
            long openPurchaseOrders,
            // Period KPIs with previous-period comparison
            MetricDelta newCustomers,
            MetricDelta enquiries,
            MetricDelta quotations,
            MetricDelta revenueBilled,
            MetricDelta revenueCollected,
            MetricDelta websiteVisits,
            // Status breakdowns
            long acceptedQuotations,
            long pendingQuotations,
            long rejectedQuotations,
            long activeProjects,
            long completedProjects,
            long paidInvoices,
            long unpaidInvoices,
            BigDecimal outstandingPayments,
            long totalTasks,
            long completedTasks,
            // Chart datasets
            List<MonthlySeriesPoint> monthlySeries,
            Map<String, Long> quotationStatusCounts,
            Map<String, Long> projectCategoryCounts,
            List<EmployeeTaskStat> employeeProgress,
            List<StockLevelStat> inventoryLevels
    ) {}

    public record SearchHit(String type, Long id, String title, String subtitle, String href) {}
}
