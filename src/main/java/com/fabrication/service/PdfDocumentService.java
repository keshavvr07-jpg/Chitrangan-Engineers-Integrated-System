package com.fabrication.service;

import com.fabrication.entity.*;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Generates clean, branded PDF Quotations and Tax Invoices for Chitrangan Enterprises
 * using the deep steel navy + warm copper palette.
 */
@Service
public class PdfDocumentService {
    private static final Color NAVY = new Color(38, 55, 70);
    private static final Color COPPER = new Color(184, 117, 69);
    private static final Color IVORY = new Color(247, 245, 240);
    private static final Color BORDER = new Color(224, 219, 210);
    private static final Color MUTED = new Color(105, 115, 123);
    private static final DateTimeFormatter DF = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    private final SettingsService settings;

    public PdfDocumentService(SettingsService settings) {
        this.settings = settings;
    }

    public byte[] quotationPdf(Quotation q) {
        Map<String, String> cfg = settings.all();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 42);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            addHeader(doc, cfg, "QUOTATION", q.getQuotationNo() + " (Rev " + q.getRevisionNo() + ")",
                    "Date: " + (q.getCreatedAt() != null ? q.getCreatedAt().toLocalDate().format(DF) : "—")
                    + "   |   Valid Until: " + (q.getValidUntil() != null ? q.getValidUntil().format(DF) : "—"));

            AppUser c = q.getEnquiry().getCustomer();
            addPartyBlock(doc, "Prepared For", c, "Enquiry Ref: " + q.getEnquiry().getEnquiryNo() + " — " + q.getEnquiry().getTitle());

            PdfPTable tbl = new PdfPTable(new float[]{1.2f, 3.8f, 1.1f, 1.4f, 1.5f});
            tbl.setWidthPercentage(100);
            tbl.setSpacingBefore(12);
            addTableHeaders(tbl, "Type", "Description", "Qty", "Rate (INR)", "Amount (INR)");
            for (QuotationItem it : q.getItems()) {
                addCell(tbl, it.getCostType().name(), Element.ALIGN_LEFT, false);
                addCell(tbl, it.getDescription(), Element.ALIGN_LEFT, false);
                addCell(tbl, it.getQuantity().stripTrailingZeros().toPlainString() + (it.getUnit() != null ? " " + it.getUnit() : ""), Element.ALIGN_RIGHT, false);
                addCell(tbl, fmt(it.getUnitRate()), Element.ALIGN_RIGHT, false);
                addCell(tbl, fmt(it.getAmount()), Element.ALIGN_RIGHT, false);
            }
            doc.add(tbl);

            PdfPTable totals = new PdfPTable(new float[]{5.5f, 2.5f});
            totals.setWidthPercentage(55);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setSpacingBefore(10);
            addTotalRow(totals, "Material Cost", "Rs. " + fmt(q.getMaterialCost()), false);
            addTotalRow(totals, "Labour Cost", "Rs. " + fmt(q.getLabourCost()), false);
            if (isPos(q.getTransportation())) addTotalRow(totals, "Transportation", "Rs. " + fmt(q.getTransportation()), false);
            if (isPos(q.getInstallation())) addTotalRow(totals, "Installation", "Rs. " + fmt(q.getInstallation()), false);
            if (isPos(q.getOtherCharges())) addTotalRow(totals, "Other Charges", "Rs. " + fmt(q.getOtherCharges()), false);
            if (isPos(q.getDiscount())) addTotalRow(totals, "Discount", "- Rs. " + fmt(q.getDiscount()), false);
            addTotalRow(totals, "Subtotal", "Rs. " + fmt(q.getSubtotal()), false);
            addTotalRow(totals, "GST (" + q.getGstPercent().stripTrailingZeros().toPlainString() + "%)", "Rs. " + fmt(q.getGstAmount()), false);
            addTotalRow(totals, "Grand Total", "Rs. " + fmt(q.getTotal()), true);
            doc.add(totals);

            if (q.getTerms() != null && !q.getTerms().isBlank()) {
                addNoteBox(doc, "Terms & Conditions", q.getTerms());
            }
            addFooter(doc, cfg);
        } catch (DocumentException e) {
            throw new IllegalStateException("Could not generate quotation PDF.", e);
        } finally {
            doc.close();
        }
        return out.toByteArray();
    }

    public byte[] invoicePdf(Invoice inv) {
        Map<String, String> cfg = settings.all();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 42);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            addHeader(doc, cfg, "TAX INVOICE", inv.getInvoiceNo(),
                    "Issue Date: " + inv.getIssueDate().format(DF)
                    + (inv.getDueDate() != null ? "   |   Due Date: " + inv.getDueDate().format(DF) : "")
                    + "   |   Status: " + inv.getStatus().name().replace('_', ' '));

            String ref = inv.getProject() != null ? "Project: " + inv.getProject().getProjectNo() + " — " + inv.getProject().getTitle()
                    : (inv.getQuotation() != null ? "Quotation Ref: " + inv.getQuotation().getQuotationNo() : "");
            addPartyBlock(doc, "Bill To", inv.getCustomer(), ref);

            PdfPTable tbl = new PdfPTable(new float[]{0.7f, 4.3f, 1.1f, 1.4f, 1.5f});
            tbl.setWidthPercentage(100);
            tbl.setSpacingBefore(12);
            addTableHeaders(tbl, "#", "Description", "Qty", "Rate (INR)", "Amount (INR)");
            int idx = 1;
            for (InvoiceItem it : inv.getItems()) {
                addCell(tbl, String.valueOf(idx++), Element.ALIGN_CENTER, false);
                addCell(tbl, it.getDescription(), Element.ALIGN_LEFT, false);
                addCell(tbl, it.getQuantity().stripTrailingZeros().toPlainString() + (it.getUnit() != null ? " " + it.getUnit() : ""), Element.ALIGN_RIGHT, false);
                addCell(tbl, fmt(it.getUnitRate()), Element.ALIGN_RIGHT, false);
                addCell(tbl, fmt(it.getAmount()), Element.ALIGN_RIGHT, false);
            }
            doc.add(tbl);

            PdfPTable totals = new PdfPTable(new float[]{5.5f, 2.5f});
            totals.setWidthPercentage(55);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setSpacingBefore(10);
            addTotalRow(totals, "Subtotal", "Rs. " + fmt(inv.getSubtotal()), false);
            addTotalRow(totals, "GST (" + inv.getGstPercent().stripTrailingZeros().toPlainString() + "%)", "Rs. " + fmt(inv.getGstAmount()), false);
            addTotalRow(totals, "Invoice Total", "Rs. " + fmt(inv.getTotalAmount()), true);
            addTotalRow(totals, "Amount Paid", "Rs. " + fmt(inv.getPaidAmount()), false);
            addTotalRow(totals, "Balance Due", "Rs. " + fmt(inv.getBalanceAmount()), true);
            doc.add(totals);

            if (!inv.getPayments().isEmpty()) {
                Paragraph ph = new Paragraph("Payment History", new Font(Font.HELVETICA, 10, Font.BOLD, NAVY));
                ph.setSpacingBefore(14);
                ph.setSpacingAfter(4);
                doc.add(ph);
                PdfPTable pt = new PdfPTable(new float[]{2f, 1.5f, 1.8f, 2.2f, 1.5f});
                pt.setWidthPercentage(100);
                addTableHeaders(pt, "Receipt No", "Date", "Method", "Reference", "Amount (INR)");
                for (Payment p : inv.getPayments()) {
                    addCell(pt, p.getPaymentNo(), Element.ALIGN_LEFT, false);
                    addCell(pt, p.getPaymentDate().format(DF), Element.ALIGN_LEFT, false);
                    addCell(pt, p.getMethod().name().replace('_', ' '), Element.ALIGN_LEFT, false);
                    addCell(pt, p.getReferenceNo() != null ? p.getReferenceNo() : "—", Element.ALIGN_LEFT, false);
                    addCell(pt, fmt(p.getAmount()), Element.ALIGN_RIGHT, false);
                }
                doc.add(pt);
            }

            if (inv.getNotes() != null && !inv.getNotes().isBlank()) {
                addNoteBox(doc, "Notes & Payment Instructions", inv.getNotes());
            }
            addFooter(doc, cfg);
        } catch (DocumentException e) {
            throw new IllegalStateException("Could not generate invoice PDF.", e);
        } finally {
            doc.close();
        }
        return out.toByteArray();
    }

    private void addHeader(Document doc, Map<String, String> cfg, String docType, String docNo, String meta) throws DocumentException {
        String company = cfg.getOrDefault("company.name", "Chitrangan Enterprises");
        if (company == null || company.isBlank()) company = "Chitrangan Enterprises";
        PdfPTable head = new PdfPTable(new float[]{6f, 4f});
        head.setWidthPercentage(100);

        PdfPCell left = new PdfPCell();
        left.setBorder(Rectangle.NO_BORDER);
        left.setBackgroundColor(NAVY);
        left.setPadding(16);
        left.addElement(new Paragraph(company, new Font(Font.HELVETICA, 18, Font.BOLD, Color.WHITE)));
        String tag = cfg.getOrDefault("company.tagline", "Precision industrial fabrication & engineering solutions");
        left.addElement(new Paragraph(tag, new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(224, 195, 165))));
        String addr = cfg.getOrDefault("company.address", "");
        if (!addr.isBlank()) left.addElement(new Paragraph(addr, new Font(Font.HELVETICA, 8, Font.NORMAL, new Color(215, 222, 228))));
        String contactLine = joinNonBlank(" | ",
                nonBlankPrefix("Phone: ", cfg.get("company.phone")),
                nonBlankPrefix("Email: ", cfg.get("company.email")),
                nonBlankPrefix("GSTIN: ", cfg.get("company.gstin")));
        if (!contactLine.isBlank()) left.addElement(new Paragraph(contactLine, new Font(Font.HELVETICA, 8, Font.NORMAL, new Color(215, 222, 228))));
        head.addCell(left);

        PdfPCell right = new PdfPCell();
        right.setBorder(Rectangle.NO_BORDER);
        right.setBackgroundColor(NAVY);
        right.setPadding(16);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph pType = new Paragraph(docType, new Font(Font.HELVETICA, 14, Font.BOLD, COPPER));
        pType.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(pType);
        Paragraph pNo = new Paragraph(docNo, new Font(Font.HELVETICA, 11, Font.BOLD, Color.WHITE));
        pNo.setAlignment(Element.ALIGN_RIGHT);
        right.addElement(pNo);
        head.addCell(right);
        doc.add(head);

        Paragraph metaP = new Paragraph(meta, new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED));
        metaP.setSpacingBefore(8);
        metaP.setSpacingAfter(8);
        doc.add(metaP);
    }

    private void addPartyBlock(Document doc, String heading, AppUser c, String ref) throws DocumentException {
        PdfPTable box = new PdfPTable(1);
        box.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(IVORY);
        cell.setBorderColor(BORDER);
        cell.setPadding(10);
        cell.addElement(new Paragraph(heading.toUpperCase(), new Font(Font.HELVETICA, 8, Font.BOLD, COPPER)));
        cell.addElement(new Paragraph(c.getFullName() + (c.getCompanyName() != null ? " — " + c.getCompanyName() : ""), new Font(Font.HELVETICA, 11, Font.BOLD, NAVY)));
        String details = joinNonBlank("  |  ", c.getEmail(), c.getPhone(), nonBlankPrefix("GSTIN: ", c.getGstNumber()));
        cell.addElement(new Paragraph(details, new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED)));
        if (c.getAddress() != null && !c.getAddress().isBlank()) {
            cell.addElement(new Paragraph(c.getAddress(), new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED)));
        }
        if (ref != null && !ref.isBlank()) {
            Paragraph rp = new Paragraph(ref, new Font(Font.HELVETICA, 9, Font.BOLD, NAVY));
            rp.setSpacingBefore(4);
            cell.addElement(rp);
        }
        box.addCell(cell);
        doc.add(box);
    }

    private void addTableHeaders(PdfPTable tbl, String... cols) {
        Font hf = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
        for (int i = 0; i < cols.length; i++) {
            PdfPCell c = new PdfPCell(new Phrase(cols[i], hf));
            c.setBackgroundColor(NAVY);
            c.setBorderColor(NAVY);
            c.setPadding(7);
            c.setHorizontalAlignment(i >= cols.length - 3 && cols.length == 5 && i >= 2 ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            tbl.addCell(c);
        }
    }

    private void addCell(PdfPTable tbl, String text, int align, boolean bold) {
        Font f = new Font(Font.HELVETICA, 9, bold ? Font.BOLD : Font.NORMAL, NAVY);
        PdfPCell c = new PdfPCell(new Phrase(text == null ? "" : text, f));
        c.setBorderColor(BORDER);
        c.setPadding(6);
        c.setHorizontalAlignment(align);
        tbl.addCell(c);
    }

    private void addTotalRow(PdfPTable tbl, String label, String val, boolean emphasize) {
        Font lf = new Font(Font.HELVETICA, emphasize ? 10 : 9, emphasize ? Font.BOLD : Font.NORMAL, emphasize ? NAVY : MUTED);
        Font vf = new Font(Font.HELVETICA, emphasize ? 10 : 9, Font.BOLD, NAVY);
        PdfPCell lc = new PdfPCell(new Phrase(label, lf));
        PdfPCell vc = new PdfPCell(new Phrase(val, vf));
        lc.setBorder(emphasize ? Rectangle.TOP : Rectangle.NO_BORDER);
        vc.setBorder(emphasize ? Rectangle.TOP : Rectangle.NO_BORDER);
        lc.setBorderColor(NAVY);
        vc.setBorderColor(NAVY);
        lc.setPadding(5);
        vc.setPadding(5);
        if (emphasize) { lc.setBackgroundColor(IVORY); vc.setBackgroundColor(IVORY); }
        vc.setHorizontalAlignment(Element.ALIGN_RIGHT);
        tbl.addCell(lc);
        tbl.addCell(vc);
    }

    private void addNoteBox(Document doc, String title, String text) throws DocumentException {
        Paragraph h = new Paragraph(title, new Font(Font.HELVETICA, 9, Font.BOLD, COPPER));
        h.setSpacingBefore(14);
        doc.add(h);
        Paragraph p = new Paragraph(text, new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED));
        p.setSpacingBefore(2);
        doc.add(p);
    }

    private void addFooter(Document doc, Map<String, String> cfg) throws DocumentException {
        String company = cfg.getOrDefault("company.name", "Chitrangan Enterprises");
        Paragraph f = new Paragraph("This is a computer-generated document from " + company + ".",
                new Font(Font.HELVETICA, 8, Font.ITALIC, MUTED));
        f.setSpacingBefore(22);
        f.setAlignment(Element.ALIGN_CENTER);
        doc.add(f);
    }

    private static String fmt(BigDecimal v) { return MONEY.format(v == null ? BigDecimal.ZERO : v); }
    private static boolean isPos(BigDecimal v) { return v != null && v.compareTo(BigDecimal.ZERO) > 0; }
    private static String nonBlankPrefix(String p, String v) { return v != null && !v.isBlank() ? p + v.trim() : ""; }
    private static String joinNonBlank(String sep, String... vals) {
        StringBuilder sb = new StringBuilder();
        for (String v : vals) {
            if (v != null && !v.isBlank()) {
                if (sb.length() > 0) sb.append(sep);
                sb.append(v.trim());
            }
        }
        return sb.toString();
    }
}
