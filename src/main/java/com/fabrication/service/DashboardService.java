package com.fabrication.service;

import com.fabrication.dto.Views.AdminDashboard;
import com.fabrication.dto.Views.AwaitingQuote;
import com.fabrication.dto.Views.CustomerDashboard;
import com.fabrication.entity.*;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Dashboard numbers are counted from the database. Revenue is not shown until payments exist (Phase 4). */
@Service
public class DashboardService {
    private static final List<ProjectStatus> ACTIVE = List.of(ProjectStatus.PLANNED, ProjectStatus.IN_PROGRESS, ProjectStatus.ON_HOLD);

    private final AppUserRepository users;
    private final EnquiryRepository enquiries;
    private final QuotationRepository quotes;
    private final ProjectRepository projects;
    private final ContactMessageRepository messages;
    private final ActivityLogService log;

    public DashboardService(AppUserRepository users, EnquiryRepository enquiries, QuotationRepository quotes, ProjectRepository projects,
                            ContactMessageRepository messages, ActivityLogService log) {
        this.users = users; this.enquiries = enquiries; this.quotes = quotes; this.projects = projects; this.messages = messages; this.log = log;
    }

    @Transactional(readOnly = true)
    public AdminDashboard admin() {
        return new AdminDashboard(users.countByRole(Role.CUSTOMER), enquiries.count(), enquiries.countByStatus(EnquiryStatus.NEW),
                projects.countByStatusIn(ACTIVE), quotes.countByStatus(QuotationStatus.SENT), quotes.countByStatus(QuotationStatus.ACCEPTED),
                quotes.countByStatus(QuotationStatus.DRAFT), messages.countBySeenFalse(), log.recent());
    }

    @Transactional(readOnly = true)
    public CustomerDashboard customer(String email) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        List<AwaitingQuote> awaiting = quotes.findByEnquiryCustomerIdAndStatus(c.getId(), QuotationStatus.SENT).stream()
                .filter(q -> !q.isExpired())
                .map(q -> new AwaitingQuote(q.getId(), q.getQuotationNo(), q.getEnquiry().getId(), q.getEnquiry().getEnquiryNo(), q.getEnquiry().getTitle(), q.getTotal(), q.getValidUntil()))
                .toList();
        return new CustomerDashboard(enquiries.countByCustomerId(c.getId()), awaiting.size(), projects.countByCustomerIdAndStatusIn(c.getId(), ACTIVE), awaiting);
    }
}
