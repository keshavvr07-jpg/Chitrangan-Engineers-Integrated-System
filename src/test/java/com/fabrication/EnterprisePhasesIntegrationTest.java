package com.fabrication;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EnterprisePhasesIntegrationTest extends IntegrationTestBase {

    @Test
    void phase2EmployeeSupplierAndTaskWorkflowWithRoleIsolation() throws Exception {
        String empEmail = "emp_" + UUID.randomUUID().toString().substring(0, 6) + "@chitrangan.in";
        String supEmail = "sup_" + UUID.randomUUID().toString().substring(0, 6) + "@steel.in";

        // Admin creates Employee with profile photo
        Map<String, Object> empReq = Map.of(
                "fullName", "Rohan Deshmukh",
                "email", empEmail,
                "phone", "9822011223",
                "password", "EmpPass123",
                "department", "Fabrication",
                "designation", "Senior Fabricator",
                "specialization", "TIG Welding & Structural Steel"
        );
        MvcResult empRes = mvc.perform(multipart("/api/admin/employees")
                        .file(new MockMultipartFile("data", "", "application/json", json.writeValueAsBytes(empReq)))
                        .file(new MockMultipartFile("photo", "rohan.png", "image/png", PNG))
                        .with(admin()).with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.hasProfilePhoto").value(true))
                .andReturn();
        long empId = idOf(empRes);

        // Admin creates Supplier
        Map<String, Object> supReq = Map.of(
                "fullName", "Vikram Joshi",
                "email", supEmail,
                "phone", "9822044556",
                "password", "SupPass123",
                "companyName", "Sahyadri Steel Traders",
                "contactPerson", "Vikram Joshi",
                "specialization", "MS Beams & SS Sheets",
                "gstNumber", "27AABCS1234F1Z5"
        );
        postJson("/api/admin/suppliers", admin(), supReq)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("SUPPLIER"))
                .andExpect(jsonPath("$.companyName").value("Sahyadri Steel Traders"));

        // Login redirects to role-specific dashboards
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", empEmail).param("password", "EmpPass123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.redirect").value("/employee/index.html"));
        mvc.perform(post("/api/auth/login").with(csrf()).param("email", supEmail).param("password", "SupPass123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SUPPLIER"))
                .andExpect(jsonPath("$.redirect").value("/supplier/index.html"));

        // Role isolation: employee & supplier cannot access admin or customer endpoints
        getAs("/api/admin/dashboard", user(empEmail).roles("EMPLOYEE")).andExpect(status().isForbidden());
        getAs("/api/customer/dashboard", user(empEmail).roles("EMPLOYEE")).andExpect(status().isForbidden());
        getAs("/api/admin/dashboard", user(supEmail).roles("SUPPLIER")).andExpect(status().isForbidden());
        getAs("/api/employee/dashboard", user(supEmail).roles("SUPPLIER")).andExpect(status().isForbidden());

        // Admin assigns task -> employee receives notification
        MvcResult taskRes = postJson("/api/admin/tasks", admin(), Map.of(
                "title", "Fabricate 40ft truss assembly",
                "description", "Cut, weld and prime ISMB 200 beams.",
                "assignedToId", empId,
                "priority", "HIGH",
                "dueDate", LocalDate.now().plusDays(5).toString()
        )).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andReturn();
        long taskId = idOf(taskRes);

        // Employee dashboard & notification check
        getAs("/api/employee/dashboard", user(empEmail).roles("EMPLOYEE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingTasks").value(1))
                .andExpect(jsonPath("$.unreadNotifications", greaterThanOrEqualTo(1)));

        // Employee completes task -> appears in work history
        putJson("/api/employee/tasks/" + taskId + "/status", user(empEmail).roles("EMPLOYEE"), Map.of(
                "status", "COMPLETED",
                "workNotes", "Completed welding and primer coat; ready for dispatch."
        )).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));

        getAs("/api/employee/history", user(empEmail).roles("EMPLOYEE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(taskId));
    }

    @Test
    void phase3InventoryStockAlertsAndPurchaseOrders() throws Exception {
        String supEmail = "invsup_" + UUID.randomUUID().toString().substring(0, 6) + "@metals.in";
        long supId = idOf(postJson("/api/admin/suppliers", admin(), Map.of(
                "fullName", "Asha Kulkarni",
                "email", supEmail,
                "phone", "9811122233",
                "password", "SupPass123",
                "companyName", "Deccan Metals Pvt Ltd"
        )).andExpect(status().isCreated()).andReturn());

        String sku = "MS-ANG-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        long matId = idOf(postJson("/api/admin/materials", admin(), Map.of(
                "sku", sku,
                "name", "MS Angle 50x50x6mm",
                "category", "Structural Steel",
                "unit", "kg",
                "currentStock", 100,
                "reorderLevel", 50,
                "unitPrice", 72.50,
                "supplierId", supId,
                "location", "Bay A-1",
                "active", true
        )).andExpect(status().isCreated()).andExpect(jsonPath("$.lowStock").value(false)).andReturn());

        // Stock out 60 kg -> balance 40 <= 50 triggers lowStock = true + admin notification
        postJson("/api/admin/materials/" + matId + "/stock", admin(), Map.of(
                "type", "STOCK_OUT",
                "quantity", 60,
                "referenceNo", "JOB-101",
                "notes", "Issued to workshop"
        )).andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStock").value(40))
                .andExpect(jsonPath("$.lowStock").value(true));

        // Create PO for supplier -> supplier sees PO in their portal
        long poId = idOf(postJson("/api/admin/purchase-orders", admin(), Map.of(
                "supplierId", supId,
                "expectedDate", LocalDate.now().plusDays(4).toString(),
                "notes", "Urgent restock",
                "items", List.of(Map.of(
                        "materialId", matId,
                        "description", "MS Angle 50x50x6mm",
                        "quantity", 200,
                        "unit", "kg",
                        "unitPrice", 70.00
                ))
        )).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ORDERED"))
                .andExpect(jsonPath("$.totalAmount").value(14000.00))
                .andReturn());

        getAs("/api/supplier/purchase-orders", user(supEmail).roles("SUPPLIER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(poId));

        // Receive PO -> stock auto-increments from 40 to 240, lowStock becomes false
        postJson("/api/admin/purchase-orders/" + poId + "/receive", admin(), Map.of())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECEIVED"));

        getAs("/api/admin/materials?q=" + sku, admin())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].currentStock").value(240))
                .andExpect(jsonPath("$.content[0].lowStock").value(false));
    }

    @Test
    void phase4And5InvoicesPaymentsPdfsAndNotifications() throws Exception {
        String custEmail = newCustomer();
        long enquiryId = createEnquiry(custEmail);
        long quoteId = createSentQuotation(enquiryId);

        // Customer & Admin can download branded Quotation PDF
        byte[] qPdf = getAs("/api/customer/quotations/" + quoteId + "/pdf", customer(custEmail))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(qPdf.length > 1000 && new String(qPdf, 0, 5).equals("%PDF-"));

        // Admin creates Invoice from Quotation
        MvcResult invRes = postJson("/api/admin/quotations/" + quoteId + "/invoice", admin(), Map.of())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andExpect(jsonPath("$.gstPercent").value(18))
                .andReturn();
        long invId = idOf(invRes);
        double total = json.readTree(invRes.getResponse().getContentAsString()).get("totalAmount").asDouble();

        // Customer sees invoice & notification
        getAs("/api/customer/invoices", customer(custEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        getAs("/api/account/notifications/unread-count", customer(custEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread", greaterThanOrEqualTo(2))); // quotation sent + invoice created

        // Record partial payment -> PARTIALLY_PAID
        postJson("/api/admin/invoices/" + invId + "/payments", admin(), Map.of(
                "amount", 1000.00,
                "method", "UPI",
                "referenceNo", "UPI-REF-001"
        )).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.paidAmount").value(1000.00));

        // Record remaining balance -> PAID
        double remaining = Math.round((total - 1000.00) * 100.0) / 100.0;
        postJson("/api/admin/invoices/" + invId + "/payments", admin(), Map.of(
                "amount", remaining,
                "method", "BANK_TRANSFER",
                "referenceNo", "NEFT-REF-002"
        )).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.balanceAmount").value(0.0));

        // Branded Invoice PDF downloads cleanly for both admin and customer
        byte[] invPdf = getAs("/api/customer/invoices/" + invId + "/pdf", customer(custEmail))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(invPdf.length > 1000 && new String(invPdf, 0, 5).equals("%PDF-"));

        // Mark all notifications read
        postJson("/api/account/notifications/read-all", customer(custEmail), Map.of())
                .andExpect(status().isNoContent());
        getAs("/api/account/notifications/unread-count", customer(custEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unread").value(0));

        // Admin analytics endpoint works
        getAs("/api/admin/analytics", admin())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalInvoices", greaterThanOrEqualTo(1)));
    }
}
