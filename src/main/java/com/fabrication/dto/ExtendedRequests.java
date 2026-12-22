package com.fabrication.dto;

import com.fabrication.entity.*;
import com.fabrication.validation.Phone;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Incoming JSON request bodies for Phases 2-5 (Staff, Tasks, Inventory, Purchasing, Billing & Payments). */
public final class ExtendedRequests {
    private ExtendedRequests() {}

    // ---- Phase 2: Employees, Suppliers & Tasks ----

    public record EmployeeCreateRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Phone String phone,
            @NotBlank @Pattern(regexp = Requests.PASSWORD_RULE, message = Requests.PASSWORD_MESSAGE) String password,
            @Size(max = 80) String department,
            @Size(max = 80) String designation,
            @Size(max = 150) String specialization,
            @Size(max = 500) String address) {}

    public record EmployeeUpdateRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Phone String phone,
            @Size(max = 80) String department,
            @Size(max = 80) String designation,
            @Size(max = 150) String specialization,
            @Size(max = 500) String address,
            boolean enabled) {}

    public record SupplierCreateRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Phone String phone,
            @NotBlank @Pattern(regexp = Requests.PASSWORD_RULE, message = Requests.PASSWORD_MESSAGE) String password,
            @NotBlank @Size(max = 150) String companyName,
            @Size(max = 100) String contactPerson,
            @Size(max = 150) String specialization,
            @Size(max = 30) String gstNumber,
            @Size(max = 500) String address) {}

    public record SupplierUpdateRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Phone String phone,
            @NotBlank @Size(max = 150) String companyName,
            @Size(max = 100) String contactPerson,
            @Size(max = 150) String specialization,
            @Size(max = 30) String gstNumber,
            @Size(max = 500) String address,
            boolean enabled) {}

    public record TaskCreateRequest(
            @NotBlank @Size(max = 150) String title,
            @Size(max = 2000) String description,
            @NotNull Long assignedToId,
            Long projectId,
            Priority priority,
            LocalDate dueDate) {}

    public record TaskUpdateRequest(
            @NotBlank @Size(max = 150) String title,
            @Size(max = 2000) String description,
            @NotNull Long assignedToId,
            Long projectId,
            @NotNull Priority priority,
            @NotNull TaskStatus status,
            LocalDate dueDate,
            @Size(max = 2000) String workNotes) {}

    public record EmployeeTaskStatusRequest(
            @NotNull TaskStatus status,
            @Size(max = 2000) String workNotes) {}

    // ---- Phase 3: Inventory & Purchasing ----

    public record MaterialRequest(
            @NotBlank @Size(max = 40) String sku,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 30) String unit,
            @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 3) BigDecimal currentStock,
            @NotNull @PositiveOrZero @Digits(integer = 11, fraction = 3) BigDecimal reorderLevel,
            @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal unitPrice,
            Long supplierId,
            @Size(max = 120) String location,
            @Size(max = 500) String description,
            boolean active) {}

    public record StockAdjustRequest(
            @NotNull StockTransactionType type,
            @NotNull @Positive @Digits(integer = 11, fraction = 3) BigDecimal quantity,
            @Size(max = 80) String referenceNo,
            @Size(max = 500) String notes) {}

    public record PoItemRequest(
            Long materialId,
            @NotBlank @Size(max = 250) String description,
            @NotNull @Positive @Digits(integer = 11, fraction = 3) BigDecimal quantity,
            @Size(max = 30) String unit,
            @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal unitPrice) {}

    public record PurchaseOrderRequest(
            @NotNull Long supplierId,
            LocalDate orderDate,
            LocalDate expectedDate,
            @Size(max = 1000) String notes,
            @NotEmpty(message = "Add at least one line item") @Valid List<PoItemRequest> items) {}

    // ---- Phase 4: Finance (Invoices & Payments) ----

    public record InvoiceItemRequest(
            @NotBlank @Size(max = 300) String description,
            @NotNull @Positive @Digits(integer = 11, fraction = 3) BigDecimal quantity,
            @Size(max = 30) String unit,
            @NotNull @PositiveOrZero @Digits(integer = 12, fraction = 2) BigDecimal unitRate) {}

    public record InvoiceCreateRequest(
            @NotNull Long customerId,
            Long projectId,
            Long quotationId,
            LocalDate issueDate,
            LocalDate dueDate,
            @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal gstPercent,
            @Size(max = 1500) String notes,
            @NotEmpty(message = "Add at least one line item") @Valid List<InvoiceItemRequest> items) {}

    public record PaymentRequest(
            @NotNull @Positive @Digits(integer = 12, fraction = 2) BigDecimal amount,
            LocalDate paymentDate,
            @NotNull PaymentMethod method,
            @Size(max = 100) String referenceNo,
            @Size(max = 500) String notes) {}
}
