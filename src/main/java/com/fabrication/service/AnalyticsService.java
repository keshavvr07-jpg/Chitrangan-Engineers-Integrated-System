package com.fabrication.service;

import com.fabrication.dto.AnalyticsDtos.*;
import com.fabrication.dto.Mapper;
import com.fabrication.entity.*;
import com.fabrication.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Real database-driven analytics engine with period filters, previous-period deltas, chart series, and global search. */
@Service
public class AnalyticsService {
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("MMM yyyy");

    private final AppUserRepository users;
    private final EnquiryRepository enquiries;
    private final QuotationRepository quotations;
    private final ProjectRepository projects;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final MaterialRepository materials;
    private final PurchaseOrderRepository purchaseOrders;
    private final EmployeeTaskRepository tasks;
    private final WebsiteVisitRepository visits;
    private final GalleryItemRepository gallery;

    public AnalyticsService(AppUserRepository users, EnquiryRepository enquiries, QuotationRepository quotations,
                            ProjectRepository projects, InvoiceRepository invoices, PaymentRepository payments,
                            MaterialRepository materials, PurchaseOrderRepository purchaseOrders,
                            EmployeeTaskRepository tasks, WebsiteVisitRepository visits, GalleryItemRepository gallery) {
        this.users = users; this.enquiries = enquiries; this.quotations = quotations;
        this.projects = projects; this.invoices = invoices; this.payments = payments;
        this.materials = materials; this.purchaseOrders = purchaseOrders;
        this.tasks = tasks; this.visits = visits; this.gallery = gallery;
    }

    @Transactional(readOnly = true)
    public DetailedAnalytics detailed(String rangeParam, LocalDate customFrom, LocalDate customTo) {
        String range = (rangeParam == null || rangeParam.isBlank()) ? "YEAR" : rangeParam.trim().toUpperCase();
        LocalDate today = LocalDate.now();
        LocalDate from;
        LocalDate to = today;

        switch (range) {
            case "TODAY" -> from = today;
            case "WEEK" -> from = today.minusDays(6);
            case "MONTH" -> from = today.withDayOfMonth(1);
            case "CUSTOM" -> {
                from = customFrom != null ? customFrom : today.minusDays(29);
                to = customTo != null ? customTo : today;
                if (from.isAfter(to)) { LocalDate tmp = from; from = to; to = tmp; }
            }
            case "ALL" -> from = LocalDate.of(2020, 1, 1);
            default -> { range = "YEAR"; from = today.minusMonths(11).withDayOfMonth(1); }
        }

        long spanDays = Math.max(1, ChronoUnit.DAYS.between(from, to) + 1);
        LocalDate prevTo = from.minusDays(1);
        LocalDate prevFrom = prevTo.minusDays(spanDays - 1);

        LocalDateTime curStart = from.atStartOfDay();
        LocalDateTime curEnd = to.plusDays(1).atStartOfDay().minusNanos(1);
        LocalDateTime prevStart = prevFrom.atStartOfDay();
        LocalDateTime prevEnd = prevTo.plusDays(1).atStartOfDay().minusNanos(1);

        // Fetch real records once inside read-only transaction
        List<AppUser> allUsers = users.findAll();
        List<Enquiry> allEnq = enquiries.findAll();
        List<Quotation> allQuotes = quotations.findAll();
        List<Project> allProjects = projects.findAll();
        List<Invoice> allInvoices = invoices.findAll();
        List<Payment> allPayments = payments.findAll();
        List<Material> allMaterials = materials.findAll();
        List<PurchaseOrder> allPos = purchaseOrders.findAll();
        List<EmployeeTask> allTasks = tasks.findAll();
        List<WebsiteVisit> curVisitsList = visits.findByVisitedAtBetween(curStart, curEnd);
        long prevVisitsCount = visits.countByVisitedAtBetween(prevStart, prevEnd);

        // Overall totals
        long totalCustomers = allUsers.stream().filter(u -> u.getRole() == Role.CUSTOMER).count();
        long totalEmployees = allUsers.stream().filter(u -> u.getRole() == Role.EMPLOYEE).count();
        long totalSuppliers = allUsers.stream().filter(u -> u.getRole() == Role.SUPPLIER).count();
        long totalMaterials = allMaterials.stream().filter(Material::isActive).count();
        long lowStockMaterials = allMaterials.stream().filter(m -> m.isActive() && m.isLowStock()).count();
        long totalPurchaseOrders = allPos.size();
        long openPurchaseOrders = allPos.stream().filter(po -> po.getStatus() == PurchaseOrderStatus.ORDERED).count();

        // Period metrics & previous-period deltas
        long curNewCust = allUsers.stream().filter(u -> u.getRole() == Role.CUSTOMER && inRange(u.getCreatedAt(), curStart, curEnd)).count();
        long prevNewCust = allUsers.stream().filter(u -> u.getRole() == Role.CUSTOMER && inRange(u.getCreatedAt(), prevStart, prevEnd)).count();

        long curEnq = allEnq.stream().filter(e -> inRange(e.getCreatedAt(), curStart, curEnd)).count();
        long prevEnq = allEnq.stream().filter(e -> inRange(e.getCreatedAt(), prevStart, prevEnd)).count();

        long curQuotes = allQuotes.stream().filter(q -> inRange(q.getCreatedAt(), curStart, curEnd)).count();
        long prevQuotes = allQuotes.stream().filter(q -> inRange(q.getCreatedAt(), prevStart, prevEnd)).count();

        final LocalDate effFrom = from;
        final LocalDate effTo = to;
        BigDecimal curBilled = allInvoices.stream()
                .filter(i -> i.getStatus() != InvoiceStatus.CANCELLED && inDateRange(i.getIssueDate(), effFrom, effTo))
                .map(Invoice::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prevBilled = allInvoices.stream()
                .filter(i -> i.getStatus() != InvoiceStatus.CANCELLED && inDateRange(i.getIssueDate(), prevFrom, prevTo))
                .map(Invoice::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal curCollected = allPayments.stream()
                .filter(p -> inDateRange(p.getPaymentDate(), effFrom, effTo))
                .map(Payment::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prevCollected = allPayments.stream()
                .filter(p -> inDateRange(p.getPaymentDate(), prevFrom, prevTo))
                .map(Payment::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Status breakdowns (within range for quotations/invoices, overall for active/completed projects & tasks)
        List<Quotation> periodQuotes = allQuotes.stream().filter(q -> inRange(q.getCreatedAt(), curStart, curEnd)).toList();
        long acceptedQ = periodQuotes.stream().filter(q -> q.getStatus() == QuotationStatus.ACCEPTED).count();
        long pendingQ = periodQuotes.stream().filter(q -> q.getStatus() == QuotationStatus.SENT || q.getStatus() == QuotationStatus.DRAFT || q.getStatus() == QuotationStatus.REVISION_REQUESTED).count();
        long rejectedQ = periodQuotes.stream().filter(q -> q.getStatus() == QuotationStatus.REJECTED).count();

        Map<String, Long> quotationStatusCounts = new LinkedHashMap<>();
        quotationStatusCounts.put("Accepted", acceptedQ);
        quotationStatusCounts.put("Pending / Sent", pendingQ);
        quotationStatusCounts.put("Rejected", rejectedQ);

        long activeProjects = allProjects.stream().filter(p -> p.getStatus() == ProjectStatus.PLANNED || p.getStatus() == ProjectStatus.IN_PROGRESS || p.getStatus() == ProjectStatus.ON_HOLD).count();
        long completedProjects = allProjects.stream().filter(p -> p.getStatus() == ProjectStatus.COMPLETED).count();

        // Project categories pie (from real projects' linked enquiry services or gallery categories if projects empty)
        Map<String, Long> projectCategoryCounts = new LinkedHashMap<>();
        for (Project p : allProjects) {
            String cat = "Fabrication";
            if (p.getQuotation() != null && p.getQuotation().getEnquiry() != null && p.getQuotation().getEnquiry().getServicesSnapshot() != null) {
                String snap = p.getQuotation().getEnquiry().getServicesSnapshot();
                cat = snap.contains(",") ? snap.substring(0, snap.indexOf(',')).trim() : snap.trim();
                if (cat.length() > 32) cat = cat.substring(0, 32) + "…";
            }
            projectCategoryCounts.merge(cat.isEmpty() ? "General" : cat, 1L, Long::sum);
        }
        if (projectCategoryCounts.isEmpty()) {
            for (GalleryItem g : gallery.findAll()) {
                String cat = g.getCategory() == null || g.getCategory().isBlank() ? "Fabrication" : g.getCategory().trim();
                projectCategoryCounts.merge(cat, 1L, Long::sum);
            }
        }

        List<Invoice> activeInvs = allInvoices.stream().filter(i -> i.getStatus() != InvoiceStatus.CANCELLED).toList();
        long paidInvoices = activeInvs.stream().filter(i -> i.getStatus() == InvoiceStatus.PAID).count();
        long unpaidInvoices = activeInvs.stream().filter(i -> i.getStatus() == InvoiceStatus.UNPAID || i.getStatus() == InvoiceStatus.PARTIALLY_PAID || i.getStatus() == InvoiceStatus.OVERDUE).count();
        BigDecimal outstandingPayments = activeInvs.stream()
                .map(Invoice::getBalanceAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalTasks = allTasks.size();
        long completedTasks = allTasks.stream().filter(t -> t.getStatus() == TaskStatus.COMPLETED).count();

        // Monthly time-series (last 6 to 12 months covering [from, to])
        YearMonth startYm = YearMonth.from(from);
        YearMonth endYm = YearMonth.from(to);
        if (ChronoUnit.MONTHS.between(startYm, endYm) < 5) {
            startYm = endYm.minusMonths(5);
        } else if (ChronoUnit.MONTHS.between(startYm, endYm) > 11) {
            startYm = endYm.minusMonths(11);
        }
        List<MonthlySeriesPoint> series = new ArrayList<>();
        YearMonth ym = startYm;
        while (!ym.isAfter(endYm)) {
            final YearMonth curYm = ym;
            BigDecimal mRev = allInvoices.stream()
                    .filter(i -> i.getStatus() != InvoiceStatus.CANCELLED && i.getIssueDate() != null && YearMonth.from(i.getIssueDate()).equals(curYm))
                    .map(Invoice::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal mCol = allPayments.stream()
                    .filter(p -> p.getPaymentDate() != null && YearMonth.from(p.getPaymentDate()).equals(curYm))
                    .map(Payment::getAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            long mQ = allQuotes.stream().filter(q -> q.getCreatedAt() != null && YearMonth.from(q.getCreatedAt()).equals(curYm)).count();
            long mE = allEnq.stream().filter(e -> e.getCreatedAt() != null && YearMonth.from(e.getCreatedAt()).equals(curYm)).count();
            long mC = allUsers.stream().filter(u -> u.getRole() == Role.CUSTOMER && u.getCreatedAt() != null && YearMonth.from(u.getCreatedAt()).equals(curYm)).count();
            long mV = curVisitsList.stream().filter(v -> v.getVisitedAt() != null && YearMonth.from(v.getVisitedAt()).equals(curYm)).count();
            series.add(new MonthlySeriesPoint(curYm.format(MONTH_FMT), mRev, mCol, mQ, mE, mC, mV));
            ym = ym.plusMonths(1);
        }

        // Employee task completion progress
        List<EmployeeTaskStat> empProgress = allUsers.stream()
                .filter(u -> u.getRole() == Role.EMPLOYEE)
                .map(u -> {
                    long tot = allTasks.stream().filter(t -> t.getAssignedTo() != null && u.getId().equals(t.getAssignedTo().getId())).count();
                    long done = allTasks.stream().filter(t -> t.getAssignedTo() != null && u.getId().equals(t.getAssignedTo().getId()) && t.getStatus() == TaskStatus.COMPLETED).count();
                    int pct = tot == 0 ? 0 : (int) Math.round((done * 100.0) / tot);
                    return new EmployeeTaskStat(u.getId(), u.getFullName(), Mapper.avatarUrl(u), tot, done, pct);
                })
                .sorted(Comparator.comparingLong(EmployeeTaskStat::totalTasks).reversed())
                .limit(10)
                .toList();

        // Inventory stock levels (top 10 active materials, low-stock prioritized)
        List<StockLevelStat> invLevels = allMaterials.stream()
                .filter(Material::isActive)
                .sorted(Comparator.comparing(Material::isLowStock).reversed().thenComparing(Material::getCurrentStock))
                .limit(10)
                .map(m -> new StockLevelStat(m.getId(), m.getSku(), m.getName(), m.getUnit(), m.getCurrentStock(), m.getReorderLevel(), m.isLowStock()))
                .toList();

        return new DetailedAnalytics(
                range, from, to, prevFrom, prevTo,
                totalCustomers, totalEmployees, totalSuppliers, totalMaterials, lowStockMaterials,
                totalPurchaseOrders, openPurchaseOrders,
                delta(curNewCust, prevNewCust),
                delta(curEnq, prevEnq),
                delta(curQuotes, prevQuotes),
                delta(curBilled, prevBilled),
                delta(curCollected, prevCollected),
                delta(curVisitsList.size(), prevVisitsCount),
                acceptedQ, pendingQ, rejectedQ,
                activeProjects, completedProjects,
                paidInvoices, unpaidInvoices, outstandingPayments,
                totalTasks, completedTasks,
                series, quotationStatusCounts, projectCategoryCounts, empProgress, invLevels
        );
    }

    @Transactional
    public void recordVisit(String pagePath, String visitorHash) {
        if (pagePath == null || pagePath.isBlank()) pagePath = "/";
        if (pagePath.length() > 150) pagePath = pagePath.substring(0, 150);
        WebsiteVisit v = new WebsiteVisit();
        v.setPagePath(pagePath);
        v.setVisitorHash(visitorHash == null || visitorHash.isBlank() ? "anon" : visitorHash.substring(0, Math.min(64, visitorHash.length())));
        v.setVisitedAt(LocalDateTime.now());
        visits.save(v);
    }

    /** Global search across customers, employees, suppliers, enquiries, projects, invoices, and materials. */
    @Transactional(readOnly = true)
    public List<SearchHit> globalSearch(String query) {
        if (query == null || query.trim().length() < 2) return List.of();
        String q = query.trim().toLowerCase();
        List<SearchHit> hits = new ArrayList<>();

        users.findAll().stream()
                .filter(u -> contains(u.getFullName(), q) || contains(u.getEmail(), q) || contains(u.getCompanyName(), q))
                .limit(5)
                .forEach(u -> {
                    String route = switch (u.getRole()) {
                        case EMPLOYEE -> "#/employees";
                        case SUPPLIER -> "#/suppliers";
                        default -> "#/customers";
                    };
                    hits.add(new SearchHit(u.getRole().name(), u.getId(), u.getFullName(), u.getEmail(), route));
                });

        enquiries.findAll().stream()
                .filter(e -> contains(e.getEnquiryNo(), q) || contains(e.getTitle(), q))
                .limit(5)
                .forEach(e -> hits.add(new SearchHit("ENQUIRY", e.getId(), e.getEnquiryNo() + " — " + e.getTitle(), e.getStatus().name(), "#/enquiries/" + e.getId())));

        projects.findAll().stream()
                .filter(p -> contains(p.getProjectNo(), q) || contains(p.getTitle(), q))
                .limit(5)
                .forEach(p -> hits.add(new SearchHit("PROJECT", p.getId(), p.getProjectNo() + " — " + p.getTitle(), p.getStatus().name() + " · " + p.getProgressPercent() + "%", "#/projects/" + p.getId())));

        invoices.findAll().stream()
                .filter(i -> contains(i.getInvoiceNo(), q) || (i.getCustomer() != null && contains(i.getCustomer().getFullName(), q)))
                .limit(5)
                .forEach(i -> hits.add(new SearchHit("INVOICE", i.getId(), i.getInvoiceNo(), i.getStatus().name() + " · ₹" + i.getTotalAmount(), "#/finance")));

        materials.findAll().stream()
                .filter(m -> contains(m.getSku(), q) || contains(m.getName(), q))
                .limit(5)
                .forEach(m -> hits.add(new SearchHit("MATERIAL", m.getId(), m.getSku() + " — " + m.getName(), m.getCurrentStock() + " " + m.getUnit(), "#/inventory")));

        return hits.stream().limit(15).toList();
    }

    private static boolean contains(String s, String q) { return s != null && s.toLowerCase().contains(q); }
    private static boolean inRange(LocalDateTime dt, LocalDateTime start, LocalDateTime end) {
        return dt != null && !dt.isBefore(start) && !dt.isAfter(end);
    }
    private static boolean inDateRange(LocalDate d, LocalDate from, LocalDate to) {
        return d != null && !d.isBefore(from) && !d.isAfter(to);
    }
    private static MetricDelta delta(long cur, long prev) { return delta(BigDecimal.valueOf(cur), BigDecimal.valueOf(prev)); }
    private static MetricDelta delta(BigDecimal cur, BigDecimal prev) {
        Double pct = null;
        if (prev.compareTo(BigDecimal.ZERO) > 0) {
            pct = cur.subtract(prev).multiply(BigDecimal.valueOf(100))
                    .divide(prev, 1, RoundingMode.HALF_UP).doubleValue();
        } else if (cur.compareTo(BigDecimal.ZERO) > 0) {
            pct = 100.0;
        } else {
            pct = 0.0;
        }
        return new MetricDelta(cur, prev, pct);
    }
}
