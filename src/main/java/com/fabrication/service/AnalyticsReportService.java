package com.fabrication.service;

import com.fabrication.dto.AnalyticsDtos.*;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

/** Generates downloadable PDF and CSV/Excel reports from real AnalyticsService data. */
@Service
public class AnalyticsReportService {
    private static final Color NAVY = new Color(30, 50, 67);
    private static final Color COPPER = new Color(181, 111, 60);
    private static final Color IVORY = new Color(248, 246, 241);
    private static final Color BORDER = new Color(220, 215, 205);

    private final SettingsService settings;

    public AnalyticsReportService(SettingsService settings) { this.settings = settings; }

    public byte[] exportPdf(DetailedAnalytics a) {
        Map<String, String> cfg = settings.all();
        String company = cfg.getOrDefault("company.name", "Chitrangan Enterprises");
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleF = new Font(Font.HELVETICA, 18, Font.BOLD, NAVY);
            Font subF = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
            Font secF = new Font(Font.HELVETICA, 12, Font.BOLD, COPPER);
            Font thF = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font tdF = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);

            Paragraph header = new Paragraph(company + " — Analytics & Performance Report", titleF);
            doc.add(header);
            doc.add(new Paragraph("Period: " + a.fromDate() + " to " + a.toDate() + " (" + a.range() + ")  |  Generated: " + LocalDate.now(), subF));
            doc.add(new Paragraph(" "));

            // KPI Summary Table
            doc.add(new Paragraph("1. Key Performance Summary", secF));
            PdfPTable kpi = new PdfPTable(new float[]{2.5f, 1.3f, 1.3f, 1.2f});
            kpi.setWidthPercentage(100);
            kpi.setSpacingBefore(6);
            addHeader(kpi, thF, "Metric", "Current Period", "Previous Period", "Change %");
            addRow(kpi, tdF, "Revenue Billed (INR)", money(a.revenueBilled().current()), money(a.revenueBilled().previous()), pct(a.revenueBilled().changePercent()));
            addRow(kpi, tdF, "Payments Collected (INR)", money(a.revenueCollected().current()), money(a.revenueCollected().previous()), pct(a.revenueCollected().changePercent()));
            addRow(kpi, tdF, "New Customer Registrations", String.valueOf(a.newCustomers().current().longValue()), String.valueOf(a.newCustomers().previous().longValue()), pct(a.newCustomers().changePercent()));
            addRow(kpi, tdF, "Enquiries Received", String.valueOf(a.enquiries().current().longValue()), String.valueOf(a.enquiries().previous().longValue()), pct(a.enquiries().changePercent()));
            addRow(kpi, tdF, "Quotations Issued", String.valueOf(a.quotations().current().longValue()), String.valueOf(a.quotations().previous().longValue()), pct(a.quotations().changePercent()));
            addRow(kpi, tdF, "Website Visits", String.valueOf(a.websiteVisits().current().longValue()), String.valueOf(a.websiteVisits().previous().longValue()), pct(a.websiteVisits().changePercent()));
            doc.add(kpi);
            doc.add(new Paragraph(" "));

            // Operational Snapshot
            doc.add(new Paragraph("2. Organization & Operations Totals", secF));
            PdfPTable ops = new PdfPTable(new float[]{2f, 1f, 2f, 1f});
            ops.setWidthPercentage(100);
            ops.setSpacingBefore(6);
            addRow(ops, tdF, "Total Customers", String.valueOf(a.totalCustomers()), "Active / Completed Projects", a.activeProjects() + " / " + a.completedProjects());
            addRow(ops, tdF, "Total Employees", String.valueOf(a.totalEmployees()), "Paid / Unpaid Invoices", a.paidInvoices() + " / " + a.unpaidInvoices());
            addRow(ops, tdF, "Total Suppliers", String.valueOf(a.totalSuppliers()), "Outstanding Balance (INR)", money(a.outstandingPayments()));
            addRow(ops, tdF, "Tracked / Low-Stock Materials", a.totalMaterials() + " / " + a.lowStockMaterials(), "Completed / Total Tasks", a.completedTasks() + " / " + a.totalTasks());
            addRow(ops, tdF, "Open / Total Purchase Orders", a.openPurchaseOrders() + " / " + a.totalPurchaseOrders(), "Accepted / Pending / Rejected Quotes", a.acceptedQuotations() + " / " + a.pendingQuotations() + " / " + a.rejectedQuotations());
            doc.add(ops);
            doc.add(new Paragraph(" "));

            // Monthly Series
            doc.add(new Paragraph("3. Monthly Trend Breakdown", secF));
            PdfPTable mt = new PdfPTable(new float[]{1.4f, 1.5f, 1.5f, 1f, 1f, 1f});
            mt.setWidthPercentage(100);
            mt.setSpacingBefore(6);
            addHeader(mt, thF, "Month", "Billed (INR)", "Collected (INR)", "Enquiries", "Quotes", "Visits");
            for (MonthlySeriesPoint pt : a.monthlySeries()) {
                addRow(mt, tdF, pt.label(), money(pt.revenue()), money(pt.collected()), String.valueOf(pt.enquiries()), String.valueOf(pt.quotations()), String.valueOf(pt.visits()));
            }
            doc.add(mt);

            doc.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not generate analytics PDF report.", ex);
        }
    }

    public byte[] exportCsv(DetailedAnalytics a) {
        StringBuilder sb = new StringBuilder();
        // UTF-8 BOM so Excel opens cleanly with ₹ / special chars
        sb.append('\uFEFF');
        sb.append("Chitrangan Enterprises - Analytics Report\n");
        sb.append("Period,").append(a.fromDate()).append(" to ").append(a.toDate()).append(",Range,").append(a.range()).append("\n\n");

        sb.append("KPI Metric,Current Period,Previous Period,Change %\n");
        csvRow(sb, "Revenue Billed (INR)", a.revenueBilled().current(), a.revenueBilled().previous(), pct(a.revenueBilled().changePercent()));
        csvRow(sb, "Payments Collected (INR)", a.revenueCollected().current(), a.revenueCollected().previous(), pct(a.revenueCollected().changePercent()));
        csvRow(sb, "New Customers", a.newCustomers().current(), a.newCustomers().previous(), pct(a.newCustomers().changePercent()));
        csvRow(sb, "Enquiries", a.enquiries().current(), a.enquiries().previous(), pct(a.enquiries().changePercent()));
        csvRow(sb, "Quotations", a.quotations().current(), a.quotations().previous(), pct(a.quotations().changePercent()));
        csvRow(sb, "Website Visits", a.websiteVisits().current(), a.websiteVisits().previous(), pct(a.websiteVisits().changePercent()));

        sb.append("\nMonthly Breakdown\n");
        sb.append("Month,Billed (INR),Collected (INR),Enquiries,Quotations,New Customers,Website Visits\n");
        for (MonthlySeriesPoint pt : a.monthlySeries()) {
            csvRow(sb, pt.label(), pt.revenue(), pt.collected(), pt.enquiries(), pt.quotations(), pt.newCustomers(), pt.visits());
        }

        sb.append("\nInventory Stock Levels\n");
        sb.append("SKU,Material,Unit,Current Stock,Reorder Level,Low Stock\n");
        for (StockLevelStat s : a.inventoryLevels()) {
            csvRow(sb, s.sku(), s.name(), s.unit(), s.currentStock(), s.reorderLevel(), s.lowStock() ? "YES" : "NO");
        }

        sb.append("\nEmployee Task Completion\n");
        sb.append("Employee,Total Tasks,Completed Tasks,Completion %\n");
        for (EmployeeTaskStat e : a.employeeProgress()) {
            csvRow(sb, e.name(), e.totalTasks(), e.completedTasks(), e.completionPercent() + "%");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void addHeader(PdfPTable t, Font f, String... cols) {
        for (String c : cols) {
            PdfPCell cell = new PdfPCell(new Phrase(c, f));
            cell.setBackgroundColor(NAVY);
            cell.setPadding(6);
            cell.setBorderColor(NAVY);
            t.addCell(cell);
        }
    }

    private static void addRow(PdfPTable t, Font f, String... cols) {
        boolean shaded = (t.getRows().size() % 2 == 1);
        for (String c : cols) {
            PdfPCell cell = new PdfPCell(new Phrase(c == null ? "" : c, f));
            if (shaded) cell.setBackgroundColor(IVORY);
            cell.setPadding(5);
            cell.setBorderColor(BORDER);
            t.addCell(cell);
        }
    }

    private static void csvRow(StringBuilder sb, Object... vals) {
        for (int i = 0; i < vals.length; i++) {
            if (i > 0) sb.append(',');
            String s = vals[i] == null ? "" : String.valueOf(vals[i]);
            if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
                s = "\"" + s.replace("\"", "\"\"") + "\"";
            }
            sb.append(s);
        }
        sb.append('\n');
    }

    private static String money(BigDecimal v) { return v == null ? "0.00" : String.format("%,.2f", v); }
    private static String pct(Double d) { return d == null ? "0%" : (d >= 0 ? "+" : "") + d + "%"; }
}
