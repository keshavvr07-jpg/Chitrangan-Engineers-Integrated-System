package com.fabrication.service;

import com.fabrication.dto.Mapper;
import com.fabrication.dto.Requests.*;
import com.fabrication.dto.Views.QuotationView;
import com.fabrication.entity.*;
import com.fabrication.exception.BadRequestException;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.repository.EnquiryRepository;
import com.fabrication.repository.QuotationRepository;
import com.fabrication.util.Numbers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Quotation rules:
 * - Only the admin writes quotations; a DRAFT is invisible to the customer.
 * - A SENT quotation never changes. Changes = a new revision (copy), which the customer must approve again.
 * - An expired quotation cannot be accepted; the admin renews it by sending a new revision.
 * - ACCEPTED amounts are locked. Admin may decide on a customer's behalf only with a reason (audited).
 */
@Service
public class QuotationService {
    private final QuotationRepository quotes;
    private final EnquiryRepository enquiries;
    private final AppUserRepository users;
    private final ActivityLogService log;
    private NotificationService notifications;

    @Autowired(required = false)
    public void setNotifications(NotificationService notifications) { this.notifications = notifications; }

    public QuotationService(QuotationRepository quotes, EnquiryRepository enquiries, AppUserRepository users, ActivityLogService log) {
        this.quotes = quotes; this.enquiries = enquiries; this.users = users; this.log = log;
    }

    @Transactional(readOnly = true)
    public QuotationView get(Long id) { return Mapper.quotation(quote(id)); }

    @Transactional
    public QuotationView create(Long enquiryId, QuotationRequest r, String actor) {
        Enquiry e = enquiries.findById(enquiryId).orElseThrow(() -> new NotFoundException("Enquiry not found."));
        if (e.getStatus() == EnquiryStatus.CLOSED) throw new ConflictException("This enquiry is closed.");
        if (!quotes.findByEnquiryIdOrderByRevisionNoDesc(enquiryId).isEmpty())
            throw new ConflictException("This enquiry already has a quotation. Use 'New revision' to change it.");
        Quotation q = new Quotation();
        q.setEnquiry(e);
        q.setQuotationNo(Numbers.quotationNo(e.getId()));
        q.setRevisionNo(1);
        apply(q, r);
        q = quotes.save(q);
        if (e.getStatus() == EnquiryStatus.NEW) e.setStatus(EnquiryStatus.IN_REVIEW);
        log.log(actor, "QUOTATION_CREATED", "Quotation", q.getId(), q.getQuotationNo() + " rev " + q.getRevisionNo() + " total " + q.getTotal());
        return Mapper.quotation(q);
    }

    @Transactional
    public QuotationView update(Long id, QuotationRequest r, String actor) {
        Quotation q = quote(id);
        if (q.getStatus() != QuotationStatus.DRAFT) throw new ConflictException("Only a draft can be edited. Create a new revision to change a sent quotation.");
        apply(q, r);
        log.log(actor, "QUOTATION_UPDATED", "Quotation", q.getId(), q.getQuotationNo() + " rev " + q.getRevisionNo() + " total " + q.getTotal());
        return Mapper.quotation(q);
    }

    @Transactional
    public QuotationView send(Long id, String actor) {
        Quotation q = quote(id);
        if (q.getStatus() != QuotationStatus.DRAFT) throw new ConflictException("Only a draft can be sent.");
        if (q.getItems().isEmpty()) throw new BadRequestException("Add at least one line item before sending.");
        if (q.getValidUntil() == null || q.getValidUntil().isBefore(LocalDate.now()))
            throw new BadRequestException("Set a validity date of today or later before sending.");
        Enquiry e = q.getEnquiry();
        List<Quotation> all = quotes.findByEnquiryIdOrderByRevisionNoDesc(e.getId());
        for (Quotation o : all) {
            if (o.getStatus() == QuotationStatus.ACCEPTED) throw new ConflictException("This enquiry already has an accepted quotation.");
        }
        for (Quotation o : all) {
            boolean live = o.getStatus() == QuotationStatus.SENT || o.getStatus() == QuotationStatus.REJECTED || o.getStatus() == QuotationStatus.REVISION_REQUESTED;
            if (live && !o.getId().equals(q.getId())) o.setStatus(QuotationStatus.SUPERSEDED);
        }
        q.setStatus(QuotationStatus.SENT);
        q.setSentAt(LocalDateTime.now());
        e.setStatus(EnquiryStatus.QUOTATION_SENT);
        log.log(actor, "QUOTATION_SENT", "Quotation", q.getId(), q.getQuotationNo() + " rev " + q.getRevisionNo() + " total " + q.getTotal());
        if (notifications != null) notifications.notifyUser(e.getCustomer(), NotificationType.QUOTATION_SENT, "Quotation sent: " + q.getQuotationNo(), "An itemised quotation for ₹" + q.getTotal() + " is ready for your review.", "#/enquiries/" + e.getId());
        return Mapper.quotation(q);
    }

    /** Copies a sent/rejected/revision-requested quotation into a new editable draft revision. */
    @Transactional
    public QuotationView revise(Long id, String actor) {
        Quotation src = quote(id);
        boolean allowed = src.getStatus() == QuotationStatus.SENT || src.getStatus() == QuotationStatus.REJECTED || src.getStatus() == QuotationStatus.REVISION_REQUESTED;
        if (!allowed) throw new ConflictException("A revision can only be made from a sent, rejected or revision-requested quotation.");
        Enquiry e = src.getEnquiry();
        for (Quotation o : quotes.findByEnquiryIdOrderByRevisionNoDesc(e.getId())) {
            if (o.getStatus() == QuotationStatus.DRAFT) throw new ConflictException("A draft revision already exists for this enquiry. Finish or send it first.");
        }
        Integer max = quotes.maxRevision(e.getId());
        Quotation q = new Quotation();
        q.setEnquiry(e);
        q.setQuotationNo(src.getQuotationNo());
        q.setRevisionNo((max == null ? 0 : max) + 1);
        q.setTransportation(src.getTransportation());
        q.setInstallation(src.getInstallation());
        q.setOtherCharges(src.getOtherCharges());
        q.setDiscount(src.getDiscount());
        q.setGstPercent(src.getGstPercent());
        q.setTerms(src.getTerms());
        q.setValidUntil(LocalDate.now().plusDays(15));
        for (QuotationItem si : src.getItems()) {
            QuotationItem i = new QuotationItem();
            i.setQuotation(q);
            i.setCostType(si.getCostType());
            i.setDescription(si.getDescription());
            i.setQuantity(si.getQuantity());
            i.setUnit(si.getUnit());
            i.setUnitRate(si.getUnitRate());
            q.getItems().add(i);
        }
        QuotationCalculator.compute(q);
        q = quotes.save(q);
        if (e.getStatus() != EnquiryStatus.CLOSED) e.setStatus(EnquiryStatus.IN_REVIEW);
        log.log(actor, "QUOTATION_REVISED", "Quotation", q.getId(), q.getQuotationNo() + " new draft revision " + q.getRevisionNo() + " from revision " + src.getRevisionNo());
        return Mapper.quotation(q);
    }

    /** Customer decision on their own, currently open quotation. */
    @Transactional
    public QuotationView decide(String email, Long id, DecisionRequest r) {
        AppUser c = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        Quotation q = quotes.findByIdAndEnquiryCustomerId(id, c.getId()).orElseThrow(() -> new NotFoundException("Quotation not found."));
        if (q.getStatus() == QuotationStatus.DRAFT) throw new NotFoundException("Quotation not found.");
        if (q.getStatus() != QuotationStatus.SENT) throw new ConflictException("This quotation is no longer open for a decision.");
        if (q.isExpired()) throw new ConflictException("This quotation expired on " + q.getValidUntil() + ". Please ask us to renew it.");
        String comment = r.comment() == null || r.comment().isBlank() ? null : r.comment().trim();
        switch (r.decision()) {
            case ACCEPT -> accept(q);
            case REJECT -> reject(q);
            case REQUEST_REVISION -> {
                if (comment == null) throw new BadRequestException("Tell us what you would like changed.");
                q.setStatus(QuotationStatus.REVISION_REQUESTED);
                q.getEnquiry().setStatus(EnquiryStatus.IN_REVIEW);
            }
        }
        q.setCustomerComment(comment);
        q.setDecidedAt(LocalDateTime.now());
        q.setDecidedBy(email);
        log.log(email, "QUOTATION_" + r.decision(), "Quotation", q.getId(), q.getQuotationNo() + " rev " + q.getRevisionNo() + (comment == null ? "" : " - " + comment));
        return Mapper.quotation(q);
    }

    /** Admin decides for the customer (e.g. approval given by phone). Reason is mandatory and stored with who/when. */
    @Transactional
    public QuotationView override(Long id, OverrideRequest r, String actor) {
        Quotation q = quote(id);
        if (q.getStatus() != QuotationStatus.SENT) throw new ConflictException("Only a sent quotation that is waiting for a decision can be overridden.");
        if (r.decision() == OverrideDecision.ACCEPTED) accept(q); else reject(q);
        LocalDateTime now = LocalDateTime.now();
        q.setOverrideReason(r.reason().trim());
        q.setOverriddenBy(actor);
        q.setOverriddenAt(now);
        q.setDecidedAt(now);
        q.setDecidedBy(actor + " (admin override)");
        log.log(actor, "QUOTATION_OVERRIDE", "Quotation", q.getId(), q.getQuotationNo() + " rev " + q.getRevisionNo() + " marked " + r.decision() + ". Reason: " + r.reason().trim());
        return Mapper.quotation(q);
    }

    private void accept(Quotation q) {
        q.setStatus(QuotationStatus.ACCEPTED);
        Enquiry e = q.getEnquiry();
        e.setStatus(EnquiryStatus.ACCEPTED);
        for (Quotation o : quotes.findByEnquiryIdOrderByRevisionNoDesc(e.getId())) {
            if (o.getStatus() == QuotationStatus.DRAFT) o.setStatus(QuotationStatus.SUPERSEDED);
        }
    }

    private void reject(Quotation q) {
        q.setStatus(QuotationStatus.REJECTED);
        q.getEnquiry().setStatus(EnquiryStatus.REJECTED);
    }

    private void apply(Quotation q, QuotationRequest r) {
        if (r.validUntil().isBefore(LocalDate.now())) throw new BadRequestException("The validity date cannot be in the past.");
        q.setTransportation(money(r.transportation()));
        q.setInstallation(money(r.installation()));
        q.setOtherCharges(money(r.otherCharges()));
        q.setDiscount(money(r.discount()));
        q.setGstPercent(r.gstPercent().setScale(2, RoundingMode.HALF_UP));
        q.setValidUntil(r.validUntil());
        q.setTerms(r.terms() == null || r.terms().isBlank() ? null : r.terms().trim());
        q.getItems().clear();
        for (ItemRequest ir : r.items()) {
            QuotationItem i = new QuotationItem();
            i.setQuotation(q);
            i.setCostType(ir.costType());
            i.setDescription(ir.description().trim());
            i.setQuantity(ir.quantity());
            i.setUnit(ir.unit() == null || ir.unit().isBlank() ? null : ir.unit().trim());
            i.setUnitRate(ir.unitRate());
            q.getItems().add(i);
        }
        QuotationCalculator.compute(q);
    }

    private static BigDecimal money(BigDecimal v) { return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP); }

    private Quotation quote(Long id) { return quotes.findById(id).orElseThrow(() -> new NotFoundException("Quotation not found.")); }
}
