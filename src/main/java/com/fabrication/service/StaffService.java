package com.fabrication.service;

import com.fabrication.dto.ExtendedRequests.*;
import com.fabrication.dto.ExtendedViews.*;
import com.fabrication.dto.Mapper;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.dto.Views.UserView;
import com.fabrication.entity.*;
import com.fabrication.exception.ConflictException;
import com.fabrication.exception.NotFoundException;
import com.fabrication.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class StaffService {
    private final AppUserRepository users;
    private final EmployeeTaskRepository tasks;
    private final ProjectRepository projects;
    private final PurchaseOrderRepository purchaseOrders;
    private final PasswordEncoder encoder;
    private final FileStorageService files;
    private final ActivityLogService log;
    private final NotificationService notifications;
    private final AccountService accounts;

    public StaffService(AppUserRepository users, EmployeeTaskRepository tasks, ProjectRepository projects,
                        PurchaseOrderRepository purchaseOrders, PasswordEncoder encoder, FileStorageService files,
                        ActivityLogService log, NotificationService notifications, AccountService accounts) {
        this.users = users; this.tasks = tasks; this.projects = projects; this.purchaseOrders = purchaseOrders;
        this.encoder = encoder; this.files = files; this.log = log; this.notifications = notifications; this.accounts = accounts;
    }

    // ---- Employees (Admin) ----

    @Transactional(readOnly = true)
    public PageResponse<UserView> listEmployees(String q, int page, int size) {
        return accounts.usersByRole(Role.EMPLOYEE, q, page, size);
    }

    @Transactional(readOnly = true)
    public List<UserView> allActiveEmployees() {
        return users.findByRoleAndEnabledTrueOrderByFullNameAsc(Role.EMPLOYEE).stream().map(Mapper::user).toList();
    }

    @Transactional(readOnly = true)
    public UserView getEmployee(Long id) { return Mapper.user(requireRole(id, Role.EMPLOYEE, "Employee")); }

    @Transactional
    public UserView createEmployee(EmployeeCreateRequest r, MultipartFile photo, String actor) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account with this email already exists.");
        String storedPhoto = (photo != null && !photo.isEmpty()) ? files.storeAvatar(photo).storedName() : null;
        AppUser u = new AppUser();
        u.setFullName(r.fullName().trim());
        u.setEmail(email);
        u.setPhone(r.phone().trim());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(Role.EMPLOYEE);
        u.setDepartment(blankToNull(r.department()));
        u.setDesignation(blankToNull(r.designation()));
        u.setSpecialization(blankToNull(r.specialization()));
        u.setAddress(blankToNull(r.address()));
        u.setProfilePhotoName(storedPhoto);
        u = users.save(u);
        log.log(actor, "EMPLOYEE_CREATED", "User", u.getId(), u.getFullName() + " (" + email + ")");
        return Mapper.user(u);
    }

    @Transactional
    public UserView updateEmployee(Long id, EmployeeUpdateRequest r, String actor) {
        AppUser u = requireRole(id, Role.EMPLOYEE, "Employee");
        u.setFullName(r.fullName().trim());
        u.setPhone(r.phone().trim());
        u.setDepartment(blankToNull(r.department()));
        u.setDesignation(blankToNull(r.designation()));
        u.setSpecialization(blankToNull(r.specialization()));
        u.setAddress(blankToNull(r.address()));
        u.setEnabled(r.enabled());
        log.log(actor, "EMPLOYEE_UPDATED", "User", u.getId(), u.getEmail());
        return Mapper.user(u);
    }

    @Transactional
    public void deleteEmployee(Long id, String actor) {
        AppUser u = requireRole(id, Role.EMPLOYEE, "Employee");
        if (tasks.countByAssignedToId(id) > 0) {
            throw new ConflictException("This employee has assigned tasks on record. Disable the account instead.");
        }
        String old = u.getProfilePhotoName();
        users.delete(u);
        if (old != null) files.delete(FileStorageService.AVATARS, old);
        log.log(actor, "EMPLOYEE_DELETED", "User", id, u.getEmail());
    }

    // ---- Suppliers (Admin) ----

    @Transactional(readOnly = true)
    public PageResponse<UserView> listSuppliers(String q, int page, int size) {
        return accounts.usersByRole(Role.SUPPLIER, q, page, size);
    }

    @Transactional(readOnly = true)
    public List<UserView> allActiveSuppliers() {
        return users.findByRoleAndEnabledTrueOrderByFullNameAsc(Role.SUPPLIER).stream().map(Mapper::user).toList();
    }

    @Transactional(readOnly = true)
    public UserView getSupplier(Long id) { return Mapper.user(requireRole(id, Role.SUPPLIER, "Supplier")); }

    @Transactional
    public UserView createSupplier(SupplierCreateRequest r, String actor) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account with this email already exists.");
        AppUser u = new AppUser();
        u.setFullName(r.fullName().trim());
        u.setEmail(email);
        u.setPhone(r.phone().trim());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(Role.SUPPLIER);
        u.setCompanyName(r.companyName().trim());
        u.setContactPerson(blankToNull(r.contactPerson()));
        u.setSpecialization(blankToNull(r.specialization()));
        u.setGstNumber(blankToNull(r.gstNumber()));
        u.setAddress(blankToNull(r.address()));
        u = users.save(u);
        log.log(actor, "SUPPLIER_CREATED", "User", u.getId(), u.getCompanyName() + " (" + email + ")");
        return Mapper.user(u);
    }

    @Transactional
    public UserView updateSupplier(Long id, SupplierUpdateRequest r, String actor) {
        AppUser u = requireRole(id, Role.SUPPLIER, "Supplier");
        u.setFullName(r.fullName().trim());
        u.setPhone(r.phone().trim());
        u.setCompanyName(r.companyName().trim());
        u.setContactPerson(blankToNull(r.contactPerson()));
        u.setSpecialization(blankToNull(r.specialization()));
        u.setGstNumber(blankToNull(r.gstNumber()));
        u.setAddress(blankToNull(r.address()));
        u.setEnabled(r.enabled());
        log.log(actor, "SUPPLIER_UPDATED", "User", u.getId(), u.getCompanyName());
        return Mapper.user(u);
    }

    @Transactional
    public void deleteSupplier(Long id, String actor) {
        AppUser u = requireRole(id, Role.SUPPLIER, "Supplier");
        if (purchaseOrders.countBySupplierId(id) > 0) {
            throw new ConflictException("This supplier has purchase orders on record. Disable the account instead.");
        }
        users.delete(u);
        log.log(actor, "SUPPLIER_DELETED", "User", id, u.getEmail());
    }

    // ---- Tasks (Admin) ----

    @Transactional(readOnly = true)
    public PageResponse<TaskView> listTasks(TaskStatus status, Long employeeId, String q, int page, int size) {
        Specification<EmployeeTask> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (employeeId != null) p.add(cb.equal(root.get("assignedTo").get("id"), employeeId));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("taskNo")), like),
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("assignedTo").get("fullName")), like)
                ));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<EmployeeTask> res = tasks.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.of(res.map(StaffService::toTaskView));
    }

    @Transactional
    public TaskView createTask(TaskCreateRequest r, String actor) {
        AppUser emp = requireRole(r.assignedToId(), Role.EMPLOYEE, "Employee");
        Project proj = r.projectId() == null ? null : projects.findById(r.projectId()).orElseThrow(() -> new NotFoundException("Project not found."));
        EmployeeTask t = new EmployeeTask();
        t.setTaskNo("TSK-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT));
        t.setTitle(r.title().trim());
        t.setDescription(blankToNull(r.description()));
        t.setAssignedTo(emp);
        t.setProject(proj);
        t.setPriority(r.priority() == null ? Priority.NORMAL : r.priority());
        t.setStatus(TaskStatus.PENDING);
        t.setDueDate(r.dueDate());
        t.setAssignedBy(actor);
        t = tasks.save(t);
        log.log(actor, "TASK_ASSIGNED", "Task", t.getId(), t.getTaskNo() + " -> " + emp.getFullName());
        notifications.notifyUser(emp, NotificationType.TASK_ASSIGNED,
                "New task assigned: " + t.getTaskNo(),
                t.getTitle() + (t.getDueDate() != null ? " (Due " + t.getDueDate() + ")" : ""),
                "#/tasks");
        return toTaskView(t);
    }

    @Transactional
    public TaskView updateTask(Long id, TaskUpdateRequest r, String actor) {
        EmployeeTask t = tasks.findById(id).orElseThrow(() -> new NotFoundException("Task not found."));
        AppUser emp = requireRole(r.assignedToId(), Role.EMPLOYEE, "Employee");
        Project proj = r.projectId() == null ? null : projects.findById(r.projectId()).orElseThrow(() -> new NotFoundException("Project not found."));
        boolean reassigned = !t.getAssignedTo().getId().equals(emp.getId());
        t.setTitle(r.title().trim());
        t.setDescription(blankToNull(r.description()));
        t.setAssignedTo(emp);
        t.setProject(proj);
        t.setPriority(r.priority());
        t.setStatus(r.status());
        t.setDueDate(r.dueDate());
        t.setWorkNotes(blankToNull(r.workNotes()));
        if (r.status() == TaskStatus.COMPLETED && t.getCompletedAt() == null) t.setCompletedAt(LocalDateTime.now());
        if (r.status() != TaskStatus.COMPLETED) t.setCompletedAt(null);
        log.log(actor, "TASK_UPDATED", "Task", t.getId(), t.getTaskNo() + " -> " + t.getStatus());
        if (reassigned) {
            notifications.notifyUser(emp, NotificationType.TASK_ASSIGNED,
                    "Task assigned: " + t.getTaskNo(), t.getTitle(), "#/tasks");
        }
        return toTaskView(t);
    }

    @Transactional
    public void deleteTask(Long id, String actor) {
        EmployeeTask t = tasks.findById(id).orElseThrow(() -> new NotFoundException("Task not found."));
        tasks.delete(t);
        log.log(actor, "TASK_DELETED", "Task", id, t.getTaskNo());
    }

    // ---- Employee Portal ----

    @Transactional(readOnly = true)
    public EmployeeDashboard employeeDashboard(String email) {
        AppUser emp = byEmail(email);
        List<TaskView> all = tasks.findByAssignedToIdOrderByCreatedAtDesc(emp.getId()).stream().map(StaffService::toTaskView).toList();
        List<TaskView> active = all.stream().filter(t -> !"COMPLETED".equals(t.status())).limit(10).toList();
        return new EmployeeDashboard(
                tasks.countByAssignedToId(emp.getId()),
                tasks.countByAssignedToIdAndStatus(emp.getId(), TaskStatus.PENDING),
                tasks.countByAssignedToIdAndStatus(emp.getId(), TaskStatus.IN_PROGRESS),
                tasks.countByAssignedToIdAndStatus(emp.getId(), TaskStatus.COMPLETED),
                notifications.unreadCount(email),
                active
        );
    }

    @Transactional(readOnly = true)
    public List<TaskView> myTasks(String email) {
        AppUser emp = byEmail(email);
        return tasks.findByAssignedToIdOrderByCreatedAtDesc(emp.getId()).stream().map(StaffService::toTaskView).toList();
    }

    @Transactional(readOnly = true)
    public List<TaskView> myWorkHistory(String email) {
        AppUser emp = byEmail(email);
        return tasks.findByAssignedToIdAndStatusOrderByCompletedAtDescCreatedAtDesc(emp.getId(), TaskStatus.COMPLETED)
                .stream().map(StaffService::toTaskView).toList();
    }

    @Transactional
    public TaskView updateMyTask(String email, Long taskId, EmployeeTaskStatusRequest r) {
        AppUser emp = byEmail(email);
        EmployeeTask t = tasks.findByIdAndAssignedToId(taskId, emp.getId())
                .orElseThrow(() -> new NotFoundException("Task not found."));
        t.setStatus(r.status());
        if (r.workNotes() != null) t.setWorkNotes(blankToNull(r.workNotes()));
        if (r.status() == TaskStatus.COMPLETED) t.setCompletedAt(LocalDateTime.now());
        else t.setCompletedAt(null);
        log.log(email, "TASK_STATUS_UPDATED", "Task", t.getId(), t.getTaskNo() + " -> " + t.getStatus());
        notifications.notifyAdmins(NotificationType.TASK_UPDATED,
                "Task " + t.getTaskNo() + " marked " + t.getStatus().name().replace('_', ' '),
                emp.getFullName() + " updated \"" + t.getTitle() + "\"",
                "#/tasks");
        return toTaskView(t);
    }

    @Transactional(readOnly = true)
    public List<UserView> employeeDirectory() {
        return users.findByRoleAndEnabledTrueOrderByFullNameAsc(Role.EMPLOYEE).stream().map(Mapper::user).toList();
    }

    // ---- Supplier Portal ----

    @Transactional(readOnly = true)
    public SupplierDashboard supplierDashboard(String email, InventoryService inventoryService) {
        AppUser sup = byEmail(email);
        List<PurchaseOrderView> orders = inventoryService.listOrdersForSupplier(email);
        BigDecimal totalVal = orders.stream()
                .filter(o -> !"CANCELLED".equals(o.status()))
                .map(PurchaseOrderView::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SupplierDashboard(
                orders.size(),
                purchaseOrders.countBySupplierIdAndStatus(sup.getId(), PurchaseOrderStatus.ORDERED),
                purchaseOrders.countBySupplierIdAndStatus(sup.getId(), PurchaseOrderStatus.RECEIVED),
                totalVal,
                notifications.unreadCount(email),
                orders.stream().limit(8).toList()
        );
    }

    public static TaskView toTaskView(EmployeeTask t) {
        AppUser e = t.getAssignedTo();
        Project p = t.getProject();
        return new TaskView(t.getId(), t.getTaskNo(), t.getTitle(), t.getDescription(),
                e.getId(), e.getFullName(), Mapper.avatarUrl(e),
                p == null ? null : p.getId(), p == null ? null : p.getProjectNo(), p == null ? null : p.getTitle(),
                t.getPriority().name(), t.getStatus().name(), t.getDueDate(), t.getCompletedAt(),
                t.getWorkNotes(), t.getAssignedBy(), t.getCreatedAt());
    }

    private AppUser requireRole(Long id, Role role, String label) {
        AppUser u = users.findById(id).orElseThrow(() -> new NotFoundException(label + " not found."));
        if (u.getRole() != role) throw new NotFoundException(label + " not found.");
        return u;
    }

    private AppUser byEmail(String email) {
        return users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
