package com.fabrication.service;

import com.fabrication.dto.ExtendedRequests.*;
import com.fabrication.dto.ExtendedViews.*;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.entity.*;
import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class FinanceService {
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final AppUserRepository users;
    private final ProjectRepository projects;
    private final QuotationRepository quotations;
    private final ActivityLogService log;
    private final NotificationService notifications;

    public FinanceService(InvoiceRepository invoices, PaymentRepository payments, AppUserRepository users,
                          ProjectRepository projects, QuotationRepository quotations,
                          ActivityLogService log, NotificationService notifications) {
        this.invoices = invoices; this.payments = payments; this.users = users;
        this.projects = projects; this.quotations = quotations;
        this.log = log; this.notifications = notifications;
    }

    @Transactional(readOnly = true)
    public FinanceSummary summary() {
        return new FinanceSummary(
                invoices.count(),
                invoices.countByStatus(InvoiceStatus.UNPAID) + invoices.countByStatus(InvoiceStatus.PARTIALLY_PAID) + invoices.countByStatus(InvoiceStatus.OVERDUE),
                invoices.countByStatus(InvoiceStatus.PAID),
                invoices.sumTotalBilled(),
                invoices.sumTotalCollected(),
                invoices.sumTotalOutstanding()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceView> searchInvoices(InvoiceStatus status, String q, int page, int size) {
        Specification<Invoice> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("invoiceNo")), like),
                        cb.like(cb.lower(root.get("customer").get("fullName")), like),
                        cb.like(cb.lower(root.get("customer").get("email")), like)
                ));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<Invoice> res = invoices.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.of(res.map(FinanceService::toInvoiceView));
    }

    @Transactional(readOnly = true)
    public InvoiceView getInvoice(Long id) {
        return toInvoiceView(invoices.findById(id).orElseThrow(() -> new NotFoundException("Invoice not found.")));
    }

    @Transactional(readOnly = true)
    public Invoice getInvoiceEntity(Long id) {
        return invoices.findById(id).orElseThrow(() -> new NotFoundException("Invoice not found."));
    }

    @Transactional(readOnly = true)
    public Invoice getCustomerInvoiceEntity(String email, Long id) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        return invoices.findByIdAndCustomerId(id, c.getId()).orElseThrow(() -> new NotFoundException("Invoice not found."));
    }

    @Transactional(readOnly = true)
    public List<InvoiceView> listForCustomer(String email) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        return invoices.findByCustomerIdOrderByCreatedAtDesc(c.getId()).stream().map(FinanceService::toInvoiceView).toList();
    }

    @Transactional
    public InvoiceView createInvoice(InvoiceCreateRequest r, String actor) {
        AppUser customer = users.findById(r.customerId()).orElseThrow(() -> new NotFoundException("Customer not found."));
        if (customer.getRole() != Role.CUSTOMER) throw new BadRequestException("Selected user is not a customer.");
        Project project = r.projectId() == null ? null : projects.findById(r.projectId()).orElseThrow(() -> new NotFoundException("Project not found."));
        Quotation quotation = r.quotationId() == null ? null : quotations.findById(r.quotationId()).orElseThrow(() -> new NotFoundException("Quotation not found."));

        Invoice inv = new Invoice();
        inv.setInvoiceNo("INV-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT));
        inv.setCustomer(customer);
        inv.setProject(project);
        inv.setQuotation(quotation);
        inv.setIssueDate(r.issueDate() != null ? r.issueDate() : LocalDate.now());
        inv.setDueDate(r.dueDate() != null ? r.dueDate() : inv.getIssueDate().plusDays(15));
        inv.setGstPercent(r.gstPercent());
        inv.setNotes(blankToNull(r.notes()));
        inv.setCreatedBy(actor);

        BigDecimal subtotal = BigDecimal.ZERO;
        for (InvoiceItemRequest ir : r.items()) {
            InvoiceItem item = new InvoiceItem();
            item.setDescription(ir.description().trim());
            item.setQuantity(ir.quantity());
            item.setUnit(blankToNull(ir.unit()));
            item.setUnitRate(ir.unitRate());
            BigDecimal amount = ir.quantity().multiply(ir.unitRate()).setScale(2, RoundingMode.HALF_UP);
            item.setAmount(amount);
            subtotal = subtotal.add(amount);
            inv.addItem(item);
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal gstAmount = subtotal.multiply(r.gstPercent()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(gstAmount).setScale(2, RoundingMode.HALF_UP);

        inv.setSubtotal(subtotal);
        inv.setGstAmount(gstAmount);
        inv.setTotalAmount(total);
        inv.setPaidAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        inv.setBalanceAmount(total);
        inv.setStatus(InvoiceStatus.UNPAID);

        inv = invoices.save(inv);
        log.log(actor, "INVOICE_CREATED", "Invoice", inv.getId(), inv.getInvoiceNo() + " total=₹" + total);
        notifications.notifyUser(customer, NotificationType.INVOICE_CREATED,
                "New Invoice: " + inv.getInvoiceNo(),
                "Invoice for ₹" + inv.getTotalAmount() + " issued. Due by " + inv.getDueDate() + ".",
                "#/invoices");
        return toInvoiceView(inv);
    }

    @Transactional
    public InvoiceView createInvoiceFromQuotation(Long quotationId, LocalDate dueDate, String actor) {
        Quotation q = quotations.findById(quotationId).orElseThrow(() -> new NotFoundException("Quotation not found."));
        List<InvoiceItemRequest> items = new ArrayList<>();
        for (QuotationItem qi : q.getItems()) {
            items.add(new InvoiceItemRequest(qi.getDescription(), qi.getQuantity(), qi.getUnit(), qi.getUnitRate()));
        }
        if (q.getTransportation() != null && q.getTransportation().compareTo(BigDecimal.ZERO) > 0) {
            items.add(new InvoiceItemRequest("Transportation charges", BigDecimal.ONE, "lot", q.getTransportation()));
        }
        if (q.getInstallation() != null && q.getInstallation().compareTo(BigDecimal.ZERO) > 0) {
            items.add(new InvoiceItemRequest("Installation charges", BigDecimal.ONE, "lot", q.getInstallation()));
        }
        if (q.getOtherCharges() != null && q.getOtherCharges().compareTo(BigDecimal.ZERO) > 0) {
            items.add(new InvoiceItemRequest("Other charges", BigDecimal.ONE, "lot", q.getOtherCharges()));
        }
        InvoiceCreateRequest req = new InvoiceCreateRequest(
                q.getEnquiry().getCustomer().getId(),
                null,
                q.getId(),
                LocalDate.now(),
                dueDate != null ? dueDate : LocalDate.now().plusDays(15),
                q.getGstPercent(),
                "Generated from Quotation " + q.getQuotationNo() + (q.getTerms() != null ? ". " + q.getTerms() : ""),
                items
        );
        return createInvoice(req, actor);
    }

    @Transactional
    public InvoiceView recordPayment(Long invoiceId, PaymentRequest r, String actor) {
        Invoice inv = invoices.findById(invoiceId).orElseThrow(() -> new NotFoundException("Invoice not found."));
        if (inv.getStatus() == InvoiceStatus.CANCELLED) throw new ConflictException("Cannot record payment on a cancelled invoice.");
        if (inv.getStatus() == InvoiceStatus.PAID) throw new ConflictException("Invoice is already fully paid.");
        if (r.amount().compareTo(inv.getBalanceAmount()) > 0) {
            throw new BadRequestException("Payment amount exceeds remaining balance of ₹" + inv.getBalanceAmount());
        }
        Payment pay = new Payment();
        pay.setPaymentNo("PAY-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT));
        pay.setInvoice(inv);
        pay.setAmount(r.amount().setScale(2, RoundingMode.HALF_UP));
        pay.setPaymentDate(r.paymentDate() != null ? r.paymentDate() : LocalDate.now());
        pay.setMethod(r.method());
        pay.setReferenceNo(blankToNull(r.referenceNo()));
        pay.setNotes(blankToNull(r.notes()));
        pay.setRecordedBy(actor);
        payments.save(pay);

        BigDecimal newPaid = inv.getPaidAmount().add(pay.getAmount()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newBal = inv.getTotalAmount().subtract(newPaid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        inv.setPaidAmount(newPaid);
        inv.setBalanceAmount(newBal);
        inv.setStatus(newBal.compareTo(BigDecimal.ZERO) == 0 ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID);
        invoices.save(inv);

        log.log(actor, "PAYMENT_RECORDED", "Invoice", inv.getId(), pay.getPaymentNo() + " ₹" + pay.getAmount() + " on " + inv.getInvoiceNo());
        notifications.notifyUser(inv.getCustomer(), NotificationType.PAYMENT_RECORDED,
                "Payment received: " + pay.getPaymentNo(),
                "₹" + pay.getAmount() + " received for Invoice " + inv.getInvoiceNo() + ". Balance: ₹" + newBal,
                "#/invoices");
        return toInvoiceView(invoices.findById(invoiceId).orElseThrow());
    }

    @Transactional
    public InvoiceView cancelInvoice(Long invoiceId, String actor) {
        Invoice inv = invoices.findById(invoiceId).orElseThrow(() -> new NotFoundException("Invoice not found."));
        if (inv.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new ConflictException("Invoices with recorded payments cannot be cancelled.");
        }
        inv.setStatus(InvoiceStatus.CANCELLED);
        inv.setBalanceAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        log.log(actor, "INVOICE_CANCELLED", "Invoice", inv.getId(), inv.getInvoiceNo());
        return toInvoiceView(inv);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentView> listPayments(int page, int size) {
        Page<Payment> res = payments.findAllByOrderByPaymentDateDescCreatedAtDesc(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PageResponse.of(res.map(FinanceService::toPaymentView));
    }

    public static InvoiceView toInvoiceView(Invoice inv) {
        AppUser c = inv.getCustomer();
        Project p = inv.getProject();
        Quotation q = inv.getQuotation();
        List<InvoiceItemView> items = inv.getItems().stream()
                .map(i -> new InvoiceItemView(i.getId(), i.getDescription(), i.getQuantity(), i.getUnit(), i.getUnitRate(), i.getAmount()))
                .toList();
        List<PaymentView> pays = inv.getPayments().stream().map(FinanceService::toPaymentView).toList();
        return new InvoiceView(inv.getId(), inv.getInvoiceNo(), c.getId(), c.getFullName(), c.getEmail(),
                p == null ? null : p.getId(), p == null ? null : p.getProjectNo(),
                q == null ? null : q.getId(), q == null ? null : q.getQuotationNo(),
                inv.getIssueDate(), inv.getDueDate(), inv.getStatus().name(),
                inv.getSubtotal(), inv.getGstPercent(), inv.getGstAmount(),
                inv.getTotalAmount(), inv.getPaidAmount(), inv.getBalanceAmount(),
                inv.getNotes(), inv.getCreatedBy(), items, pays, inv.getCreatedAt());
    }

    public static PaymentView toPaymentView(Payment p) {
        return new PaymentView(p.getId(), p.getPaymentNo(), p.getInvoice().getId(), p.getInvoice().getInvoiceNo(),
                p.getInvoice().getCustomer().getFullName(), p.getAmount(), p.getPaymentDate(),
                p.getMethod().name(), p.getReferenceNo(), p.getNotes(), p.getRecordedBy(), p.getCreatedAt());
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
