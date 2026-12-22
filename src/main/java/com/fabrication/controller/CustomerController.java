package com.fabrication.controller;

import com.fabrication.dto.ExtendedViews.InvoiceView;
import com.fabrication.dto.Requests.DecisionRequest;
import com.fabrication.dto.Requests.EnquiryCreateRequest;
import com.fabrication.dto.Views.*;
import com.fabrication.entity.AppUser;
import com.fabrication.entity.Invoice;
import com.fabrication.entity.Quotation;
import com.fabrication.entity.QuotationStatus;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.AppUserRepository;
import com.fabrication.repository.QuotationRepository;
import com.fabrication.service.*;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;

/** Every method works only on the signed-in customer's own records (the services check ownership). */
@RestController
@RequestMapping("/api/customer")
public class CustomerController {
    private final EnquiryService enquiries;
    private final QuotationService quotations;
    private final ProjectService projects;
    private final DashboardService dashboard;
    private final FinanceService finance;
    private final PdfDocumentService pdfs;
    private final QuotationRepository quoteRepo;
    private final AppUserRepository users;

    public CustomerController(EnquiryService enquiries, QuotationService quotations, ProjectService projects,
                              DashboardService dashboard, FinanceService finance, PdfDocumentService pdfs,
                              QuotationRepository quoteRepo, AppUserRepository users) {
        this.enquiries = enquiries; this.quotations = quotations; this.projects = projects;
        this.dashboard = dashboard; this.finance = finance; this.pdfs = pdfs;
        this.quoteRepo = quoteRepo; this.users = users;
    }

    @GetMapping("/dashboard") public CustomerDashboard dashboard(Principal p) { return dashboard.customer(p.getName()); }

    @GetMapping("/enquiries") public List<EnquirySummary> list(Principal p) { return enquiries.listForCustomer(p.getName()); }

    @GetMapping("/enquiries/{id}") public EnquiryDetail detail(Principal p, @PathVariable Long id) { return enquiries.detailForCustomer(p.getName(), id); }

    @PostMapping(path = "/enquiries", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EnquiryDetail create(Principal p, @Valid @RequestPart("data") EnquiryCreateRequest data,
                                @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return enquiries.create(p.getName(), data, files);
    }

    @GetMapping("/enquiries/{eid}/attachments/{aid}")
    public ResponseEntity<Resource> attachment(Principal p, @PathVariable Long eid, @PathVariable Long aid) {
        return Responses.download(enquiries.attachmentForCustomer(p.getName(), eid, aid));
    }

    @PostMapping("/quotations/{id}/decision")
    public QuotationView decide(Principal p, @PathVariable Long id, @Valid @RequestBody DecisionRequest r) { return quotations.decide(p.getName(), id, r); }

    @GetMapping("/quotations/{id}/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> quotationPdf(Principal p, @PathVariable Long id) {
        AppUser c = users.findByEmailIgnoreCase(p.getName()).orElseThrow(() -> new NotFoundException("Account not found."));
        Quotation q = quoteRepo.findByIdAndEnquiryCustomerId(id, c.getId())
                .orElseThrow(() -> new NotFoundException("Quotation not found."));
        if (q.getStatus() == QuotationStatus.DRAFT) throw new NotFoundException("Quotation not found.");
        return AdminFinanceController.pdfResponse(pdfs.quotationPdf(q), q.getQuotationNo() + ".pdf");
    }

    @GetMapping("/projects") public List<ProjectSummary> projects(Principal p) { return projects.listForCustomer(p.getName()); }

    @GetMapping("/projects/{id}") public ProjectDetail project(Principal p, @PathVariable Long id) { return projects.detailForCustomer(p.getName(), id); }

    @GetMapping("/invoices") public List<InvoiceView> invoices(Principal p) { return finance.listForCustomer(p.getName()); }

    @GetMapping("/invoices/{id}/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> invoicePdf(Principal p, @PathVariable Long id) {
        Invoice inv = finance.getCustomerInvoiceEntity(p.getName(), id);
        return AdminFinanceController.pdfResponse(pdfs.invoicePdf(inv), inv.getInvoiceNo() + ".pdf");
    }
}
