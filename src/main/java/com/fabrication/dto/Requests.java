package com.fabrication.dto;

import com.fabrication.entity.CostType;
import com.fabrication.entity.EnquiryStatus;
import com.fabrication.entity.Priority;
import com.fabrication.entity.ProjectStatus;
import com.fabrication.validation.Phone;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Incoming JSON bodies. Validation runs on the server regardless of what the browser does. */
public final class Requests {
    private Requests() {}

    public static final String PASSWORD_RULE = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$";
    public static final String PASSWORD_MESSAGE = "Password must be 8-72 characters and include letters and numbers";

    public enum Decision { ACCEPT, REJECT, REQUEST_REVISION }
    public enum OverrideDecision { ACCEPTED, REJECTED }

    public record RegisterRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Phone String phone,
            @Size(max = 150) String companyName,
            @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password) {}

    public record ProfileRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Phone String phone,
            @Size(max = 150) String companyName,
            @Size(max = 500) String address) {}

    public record PasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword) {}

    public record CustomerUpdateRequest(
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Phone String phone,
            @Size(max = 150) String companyName,
            @Size(max = 500) String address,
            boolean enabled) {}

    public record EnquiryCreateRequest(
            @NotEmpty(message = "Select at least one service") List<Long> serviceIds,
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 3000) String description,
            @NotBlank @Size(max = 500) String siteAddress,
            Priority priority) {}

    public record EnquiryUpdateRequest(
            @NotNull EnquiryStatus status,
            @NotNull Priority priority,
            @Size(max = 2000) String adminRemarks,
            LocalDate followUpDate) {}

    public record ItemRequest(
            @NotNull CostType costType,
            @NotBlank @Size(max = 300) String description,
            @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal quantity,
            @Size(max = 30) String unit,
            @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal unitRate) {}

    public record QuotationRequest(
            @NotEmpty(message = "Add at least one line item") @Valid List<ItemRequest> items,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal transportation,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal installation,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal otherCharges,
            @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal discount,
            @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal gstPercent,
            @NotNull LocalDate validUntil,
            @Size(max = 2000) String terms) {}

    public record DecisionRequest(@NotNull Decision decision, @Size(max = 1000) String comment) {}

    public record OverrideRequest(
            @NotNull OverrideDecision decision,
            @NotBlank @Size(min = 10, max = 500, message = "Give a reason of at least 10 characters") String reason) {}

    public record ProjectCreateRequest(
            @Size(max = 150) String title,
            LocalDate startDate,
            LocalDate expectedCompletion,
            @Size(max = 500) String siteAddress) {}

    public record ProjectEditRequest(
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Size(max = 3000) String description,
            @NotBlank @Size(max = 500) String siteAddress,
            @NotNull ProjectStatus status,
            LocalDate startDate,
            LocalDate expectedCompletion,
            LocalDate actualCompletion) {}

    public record ProgressRequest(
            @NotBlank @Size(max = 1500) String message,
            @NotNull @Min(0) @Max(100) Integer progressPercent,
            boolean visibleToCustomer) {}

    public record MilestoneRequest(@NotBlank @Size(max = 150) String title, LocalDate dueDate) {}

    public record ContactRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Email @Size(max = 150) String email,
            @Phone String phone,
            @NotBlank @Size(max = 3000) String message) {}

    public record CategoryRequest(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 1000) String description,
            @Size(max = 60) String icon,
            int sortOrder,
            boolean active) {}

    public record ServiceRequest(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 2000) String description,
            int sortOrder,
            boolean active,
            @Size(max = 250) String imageUrl,
            Boolean featured) {}
}
