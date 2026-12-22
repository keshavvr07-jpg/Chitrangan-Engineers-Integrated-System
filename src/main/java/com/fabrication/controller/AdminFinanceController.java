package com.fabrication.controller;

import com.fabrication.dto.ExtendedRequests.*;
import com.fabrication.dto.ExtendedViews.*;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.entity.Invoice;
import com.fabrication.entity.InvoiceStatus;
import com.fabrication.entity.Quotation;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.QuotationRepository;
import com.fabrication.service.FinanceService;
import com.fabrication.service.PdfDocumentService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;

/** Admin endpoints for Invoices, Payments, Finance Summary, and Branded PDF Downloads. */
@RestController
@RequestMapping("/api/admin")
public class AdminFinanceController {
    private final FinanceService finance;
    private final PdfDocumentService pdfs;
    private final QuotationRepository quotations;

    public AdminFinanceController(FinanceService finance, PdfDocumentService pdfs, QuotationRepository quotations) {
        this.finance = finance; this.pdfs = pdfs; this.quotations = quotations;
    }

    @GetMapping("/finance/summary")
    public FinanceSummary summary() { return finance.summary(); }

    @GetMapping("/invoices")
    public PageResponse<InvoiceView> invoices(@RequestParam(required = false) InvoiceStatus status,
                                              @RequestParam(required = false) String q,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return finance.searchInvoices(status, q, page, size);
    }

    @GetMapping("/invoices/{id}")
    public InvoiceView invoice(@PathVariable Long id) { return finance.getInvoice(id); }

    @PostMapping("/invoices")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceView createInvoice(Principal p, @Valid @RequestBody InvoiceCreateRequest r) {
        return finance.createInvoice(r, p.getName());
    }

    @PostMapping("/quotations/{id}/invoice")
    @ResponseStatus(HttpStatus.CREATED)
    public InvoiceView invoiceFromQuotation(Principal p, @PathVariable Long id,
                                            @RequestParam(required = false) LocalDate dueDate) {
        return finance.createInvoiceFromQuotation(id, dueDate, p.getName());
    }

    @PostMapping("/invoices/{id}/payments")
    public InvoiceView recordPayment(Principal p, @PathVariable Long id, @Valid @RequestBody PaymentRequest r) {
        return finance.recordPayment(id, r, p.getName());
    }

    @PostMapping("/invoices/{id}/cancel")
    public InvoiceView cancelInvoice(Principal p, @PathVariable Long id) {
        return finance.cancelInvoice(id, p.getName());
    }

    @GetMapping("/payments")
    public PageResponse<PaymentView> payments(@RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "25") int size) {
        return finance.listPayments(page, size);
    }

    @GetMapping("/invoices/{id}/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> invoicePdf(@PathVariable Long id) {
        Invoice inv = finance.getInvoiceEntity(id);
        byte[] bytes = pdfs.invoicePdf(inv);
        return pdfResponse(bytes, inv.getInvoiceNo() + ".pdf");
    }

    @GetMapping("/quotations/{id}/pdf")
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> quotationPdf(@PathVariable Long id) {
        Quotation q = quotations.findById(id).orElseThrow(() -> new NotFoundException("Quotation not found."));
        byte[] bytes = pdfs.quotationPdf(q);
        return pdfResponse(bytes, q.getQuotationNo() + ".pdf");
    }

    public static ResponseEntity<byte[]> pdfResponse(byte[] bytes, String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(bytes);
    }
}
