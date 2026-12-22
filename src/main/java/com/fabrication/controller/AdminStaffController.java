package com.fabrication.controller;

import com.fabrication.dto.ExtendedRequests.*;
import com.fabrication.dto.ExtendedViews.*;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.dto.Views.UserView;
import com.fabrication.entity.*;
import com.fabrication.repository.*;
import com.fabrication.service.NotificationService;
import com.fabrication.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.security.Principal;
import java.util.List;

/** Admin endpoints for Employees, Suppliers, Task Assignment, and Extended Analytics. */
@RestController
@RequestMapping("/api/admin")
public class AdminStaffController {
    private final StaffService staff;
    private final AppUserRepository users;
    private final EmployeeTaskRepository tasks;
    private final MaterialRepository materials;
    private final PurchaseOrderRepository orders;
    private final InvoiceRepository invoices;
    private final NotificationService notifications;

    public AdminStaffController(StaffService staff, AppUserRepository users, EmployeeTaskRepository tasks,
                                MaterialRepository materials, PurchaseOrderRepository orders,
                                InvoiceRepository invoices, NotificationService notifications) {
        this.staff = staff; this.users = users; this.tasks = tasks; this.materials = materials;
        this.orders = orders; this.invoices = invoices; this.notifications = notifications;
    }

    @GetMapping("/analytics")
    public AdminAnalytics analytics(Principal p) {
        long openTasks = tasks.countByStatus(TaskStatus.PENDING) + tasks.countByStatus(TaskStatus.IN_PROGRESS) + tasks.countByStatus(TaskStatus.ON_HOLD);
        return new AdminAnalytics(
                users.countByRole(Role.EMPLOYEE),
                users.countByRole(Role.SUPPLIER),
                openTasks,
                materials.countLowStock(),
                orders.countByStatus(PurchaseOrderStatus.ORDERED),
                invoices.count(),
                invoices.sumTotalBilled(),
                invoices.sumTotalCollected(),
                invoices.sumTotalOutstanding(),
                notifications.unreadCount(p.getName())
        );
    }

    // ---- Employees ----
    @GetMapping("/employees")
    public PageResponse<UserView> employees(@RequestParam(required = false) String q,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return staff.listEmployees(q, page, size);
    }

    @GetMapping("/employees/all")
    public List<UserView> allActiveEmployees() { return staff.allActiveEmployees(); }

    @GetMapping("/employees/{id}")
    public UserView employee(@PathVariable Long id) { return staff.getEmployee(id); }

    @PostMapping(path = "/employees", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public UserView createEmployee(Principal p, @Valid @RequestBody EmployeeCreateRequest r) {
        return staff.createEmployee(r, null, p.getName());
    }

    @PostMapping(path = "/employees", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public UserView createEmployeeMultipart(Principal p, @Valid @RequestPart("data") EmployeeCreateRequest r,
                                            @RequestPart(value = "photo", required = false) MultipartFile photo) {
        return staff.createEmployee(r, photo, p.getName());
    }

    @PutMapping("/employees/{id}")
    public UserView updateEmployee(Principal p, @PathVariable Long id, @Valid @RequestBody EmployeeUpdateRequest r) {
        return staff.updateEmployee(id, r, p.getName());
    }

    @DeleteMapping("/employees/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(Principal p, @PathVariable Long id) { staff.deleteEmployee(id, p.getName()); }

    // ---- Suppliers ----
    @GetMapping("/suppliers")
    public PageResponse<UserView> suppliers(@RequestParam(required = false) String q,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return staff.listSuppliers(q, page, size);
    }

    @GetMapping("/suppliers/all")
    public List<UserView> allActiveSuppliers() { return staff.allActiveSuppliers(); }

    @GetMapping("/suppliers/{id}")
    public UserView supplier(@PathVariable Long id) { return staff.getSupplier(id); }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView createSupplier(Principal p, @Valid @RequestBody SupplierCreateRequest r) {
        return staff.createSupplier(r, p.getName());
    }

    @PutMapping("/suppliers/{id}")
    public UserView updateSupplier(Principal p, @PathVariable Long id, @Valid @RequestBody SupplierUpdateRequest r) {
        return staff.updateSupplier(id, r, p.getName());
    }

    @DeleteMapping("/suppliers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSupplier(Principal p, @PathVariable Long id) { staff.deleteSupplier(id, p.getName()); }

    // ---- Tasks ----
    @GetMapping("/tasks")
    public PageResponse<TaskView> tasks(@RequestParam(required = false) TaskStatus status,
                                        @RequestParam(required = false) Long employeeId,
                                        @RequestParam(required = false) String q,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "25") int size) {
        return staff.listTasks(status, employeeId, q, page, size);
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskView createTask(Principal p, @Valid @RequestBody TaskCreateRequest r) {
        return staff.createTask(r, p.getName());
    }

    @PutMapping("/tasks/{id}")
    public TaskView updateTask(Principal p, @PathVariable Long id, @Valid @RequestBody TaskUpdateRequest r) {
        return staff.updateTask(id, r, p.getName());
    }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(Principal p, @PathVariable Long id) { staff.deleteTask(id, p.getName()); }
}
