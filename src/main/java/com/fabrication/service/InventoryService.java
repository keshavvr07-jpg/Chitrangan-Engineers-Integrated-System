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
public class InventoryService {
    private final MaterialRepository materials;
    private final StockTransactionRepository transactions;
    private final PurchaseOrderRepository orders;
    private final AppUserRepository users;
    private final ActivityLogService log;
    private final NotificationService notifications;

    public InventoryService(MaterialRepository materials, StockTransactionRepository transactions,
                            PurchaseOrderRepository orders, AppUserRepository users,
                            ActivityLogService log, NotificationService notifications) {
        this.materials = materials; this.transactions = transactions; this.orders = orders;
        this.users = users; this.log = log; this.notifications = notifications;
    }

    // ---- Inventory Summary ----

    @Transactional(readOnly = true)
    public InventorySummary summary() {
        List<Material> all = materials.findAll();
        BigDecimal totalValue = all.stream()
                .filter(Material::isActive)
                .map(m -> m.getCurrentStock().multiply(m.getUnitPrice()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        List<MaterialView> low = materials.findLowStock().stream().map(InventoryService::toMaterialView).toList();
        return new InventorySummary(
                materials.countByActiveTrue(),
                low.size(),
                orders.countByStatus(PurchaseOrderStatus.ORDERED),
                totalValue,
                low
        );
    }

    // ---- Materials ----

    @Transactional(readOnly = true)
    public PageResponse<MaterialView> searchMaterials(String category, Boolean lowStockOnly, String q, int page, int size) {
        Specification<Material> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (category != null && !category.isBlank()) {
                p.add(cb.equal(cb.lower(root.get("category")), category.trim().toLowerCase(Locale.ROOT)));
            }
            if (Boolean.TRUE.equals(lowStockOnly)) {
                p.add(cb.isTrue(root.get("active")));
                p.add(cb.lessThanOrEqualTo(root.get("currentStock"), root.get("reorderLevel")));
            }
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("sku")), like),
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("category")), like)
                ));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<Material> res = materials.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("name")));
        return PageResponse.of(res.map(InventoryService::toMaterialView));
    }

    @Transactional(readOnly = true)
    public List<MaterialView> allMaterials() {
        return materials.findAll(Sort.by("name")).stream().map(InventoryService::toMaterialView).toList();
    }

    @Transactional
    public MaterialView createMaterial(MaterialRequest r, String actor) {
        String sku = r.sku().trim().toUpperCase(Locale.ROOT);
        if (materials.existsBySkuIgnoreCase(sku)) throw new ConflictException("A material with SKU " + sku + " already exists.");
        Material m = new Material();
        applyMaterial(m, sku, r);
        m = materials.save(m);
        if (m.getCurrentStock().compareTo(BigDecimal.ZERO) > 0) {
            recordTransaction(m, StockTransactionType.STOCK_IN, m.getCurrentStock(), m.getCurrentStock(), "OPENING", "Opening stock", actor);
        }
        checkLowStockAlert(m);
        log.log(actor, "MATERIAL_CREATED", "Material", m.getId(), m.getSku() + " - " + m.getName());
        return toMaterialView(m);
    }

    @Transactional
    public MaterialView updateMaterial(Long id, MaterialRequest r, String actor) {
        Material m = materials.findById(id).orElseThrow(() -> new NotFoundException("Material not found."));
        String sku = r.sku().trim().toUpperCase(Locale.ROOT);
        if (materials.existsBySkuIgnoreCaseAndIdNot(sku, id)) throw new ConflictException("Another material already uses SKU " + sku + ".");
        applyMaterial(m, sku, r);
        checkLowStockAlert(m);
        log.log(actor, "MATERIAL_UPDATED", "Material", m.getId(), m.getSku() + " - " + m.getName());
        return toMaterialView(m);
    }

    @Transactional
    public MaterialView adjustStock(Long materialId, StockAdjustRequest r, String actor) {
        Material m = materials.findById(materialId).orElseThrow(() -> new NotFoundException("Material not found."));
        BigDecimal next;
        if (r.type() == StockTransactionType.STOCK_IN) {
            next = m.getCurrentStock().add(r.quantity());
        } else if (r.type() == StockTransactionType.STOCK_OUT) {
            if (m.getCurrentStock().compareTo(r.quantity()) < 0) {
                throw new BadRequestException("Insufficient stock. Current available: " + m.getCurrentStock() + " " + m.getUnit());
            }
            next = m.getCurrentStock().subtract(r.quantity());
        } else {
            next = r.quantity();
        }
        m.setCurrentStock(next);
        materials.save(m);
        recordTransaction(m, r.type(), r.quantity(), next, r.referenceNo(), r.notes(), actor);
        checkLowStockAlert(m);
        log.log(actor, "STOCK_" + r.type().name(), "Material", m.getId(), m.getSku() + " qty=" + r.quantity() + " bal=" + next);
        return toMaterialView(m);
    }

    @Transactional(readOnly = true)
    public PageResponse<StockTransactionView> listTransactions(int page, int size) {
        Page<StockTransaction> res = transactions.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PageResponse.of(res.map(InventoryService::toTxView));
    }

    @Transactional(readOnly = true)
    public List<StockTransactionView> materialTransactions(Long materialId) {
        return transactions.findByMaterialIdOrderByCreatedAtDesc(materialId).stream().map(InventoryService::toTxView).toList();
    }

    // ---- Purchase Orders ----

    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderView> listPurchaseOrders(PurchaseOrderStatus status, String q, int page, int size) {
        Specification<PurchaseOrder> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (status != null) p.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("poNo")), like),
                        cb.like(cb.lower(root.get("supplier").get("fullName")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("supplier").get("companyName"), "")), like)
                ));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        Page<PurchaseOrder> res = orders.findAll(spec, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.of(res.map(InventoryService::toPoView));
    }

    @Transactional(readOnly = true)
    public PurchaseOrderView getPurchaseOrder(Long id) {
        return toPoView(orders.findById(id).orElseThrow(() -> new NotFoundException("Purchase order not found.")));
    }

    @Transactional
    public PurchaseOrderView createPurchaseOrder(PurchaseOrderRequest r, String actor) {
        AppUser supplier = users.findById(r.supplierId()).orElseThrow(() -> new NotFoundException("Supplier not found."));
        if (supplier.getRole() != Role.SUPPLIER) throw new BadRequestException("Selected user is not a supplier.");
        PurchaseOrder po = new PurchaseOrder();
        po.setPoNo("PO-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT));
        po.setSupplier(supplier);
        po.setStatus(PurchaseOrderStatus.ORDERED);
        po.setOrderDate(r.orderDate() != null ? r.orderDate() : LocalDate.now());
        po.setExpectedDate(r.expectedDate());
        po.setNotes(blankToNull(r.notes()));
        po.setCreatedBy(actor);

        BigDecimal total = BigDecimal.ZERO;
        for (PoItemRequest ir : r.items()) {
            PurchaseOrderItem item = new PurchaseOrderItem();
            if (ir.materialId() != null) {
                Material mat = materials.findById(ir.materialId()).orElseThrow(() -> new NotFoundException("Material not found."));
                item.setMaterial(mat);
                if (ir.unit() == null || ir.unit().isBlank()) item.setUnit(mat.getUnit());
                else item.setUnit(ir.unit().trim());
            } else {
                item.setUnit(blankToNull(ir.unit()));
            }
            item.setDescription(ir.description().trim());
            item.setQuantity(ir.quantity());
            item.setUnitPrice(ir.unitPrice());
            BigDecimal amount = ir.quantity().multiply(ir.unitPrice()).setScale(2, RoundingMode.HALF_UP);
            item.setAmount(amount);
            total = total.add(amount);
            po.addItem(item);
        }
        po.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
        po = orders.save(po);
        log.log(actor, "PO_CREATED", "PurchaseOrder", po.getId(), po.getPoNo() + " (" + supplier.getCompanyName() + ")");
        notifications.notifyUser(supplier, NotificationType.PURCHASE_ORDER,
                "New Purchase Order: " + po.getPoNo(),
                "Order total ₹" + po.getTotalAmount() + (po.getExpectedDate() != null ? " — Expected by " + po.getExpectedDate() : ""),
                "#/orders");
        return toPoView(po);
    }

    @Transactional
    public PurchaseOrderView receivePurchaseOrder(Long id, String actor) {
        PurchaseOrder po = orders.findById(id).orElseThrow(() -> new NotFoundException("Purchase order not found."));
        if (po.getStatus() == PurchaseOrderStatus.RECEIVED) throw new ConflictException("Purchase order is already marked received.");
        if (po.getStatus() == PurchaseOrderStatus.CANCELLED) throw new ConflictException("Cancelled purchase orders cannot be received.");
        po.setStatus(PurchaseOrderStatus.RECEIVED);
        po.setReceivedDate(LocalDate.now());
        for (PurchaseOrderItem item : po.getItems()) {
            if (item.getMaterial() != null) {
                Material m = item.getMaterial();
                BigDecimal next = m.getCurrentStock().add(item.getQuantity());
                m.setCurrentStock(next);
                materials.save(m);
                recordTransaction(m, StockTransactionType.STOCK_IN, item.getQuantity(), next, po.getPoNo(), "Received via " + po.getPoNo(), actor);
            }
        }
        log.log(actor, "PO_RECEIVED", "PurchaseOrder", po.getId(), po.getPoNo());
        notifications.notifyUser(po.getSupplier(), NotificationType.PURCHASE_ORDER,
                "Purchase Order received: " + po.getPoNo(),
                "Chitrangan Enterprises confirmed receipt of " + po.getPoNo() + ".",
                "#/orders");
        return toPoView(po);
    }

    @Transactional
    public PurchaseOrderView cancelPurchaseOrder(Long id, String actor) {
        PurchaseOrder po = orders.findById(id).orElseThrow(() -> new NotFoundException("Purchase order not found."));
        if (po.getStatus() == PurchaseOrderStatus.RECEIVED) throw new ConflictException("Received purchase orders cannot be cancelled.");
        po.setStatus(PurchaseOrderStatus.CANCELLED);
        log.log(actor, "PO_CANCELLED", "PurchaseOrder", po.getId(), po.getPoNo());
        return toPoView(po);
    }

    // ---- Supplier Portal ----

    @Transactional(readOnly = true)
    public List<PurchaseOrderView> listOrdersForSupplier(String email) {
        AppUser supplier = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        return orders.findBySupplierIdOrderByCreatedAtDesc(supplier.getId()).stream().map(InventoryService::toPoView).toList();
    }

    @Transactional(readOnly = true)
    public PurchaseOrderView getOrderForSupplier(String email, Long id) {
        AppUser supplier = users.findByEmailIgnoreCase(email).orElseThrow(() -> new NotFoundException("Account not found."));
        PurchaseOrder po = orders.findByIdAndSupplierId(id, supplier.getId())
                .orElseThrow(() -> new NotFoundException("Purchase order not found."));
        return toPoView(po);
    }

    private void applyMaterial(Material m, String sku, MaterialRequest r) {
        m.setSku(sku);
        m.setName(r.name().trim());
        m.setCategory(r.category().trim());
        m.setUnit(r.unit().trim());
        m.setCurrentStock(r.currentStock());
        m.setReorderLevel(r.reorderLevel());
        m.setUnitPrice(r.unitPrice());
        m.setLocation(blankToNull(r.location()));
        m.setDescription(blankToNull(r.description()));
        m.setActive(r.active());
        if (r.supplierId() != null) {
            AppUser sup = users.findById(r.supplierId()).orElseThrow(() -> new NotFoundException("Supplier not found."));
            if (sup.getRole() != Role.SUPPLIER) throw new BadRequestException("Selected user is not a supplier.");
            m.setSupplier(sup);
        } else {
            m.setSupplier(null);
        }
    }

    private void recordTransaction(Material m, StockTransactionType type, BigDecimal qty, BigDecimal bal,
                                   String ref, String notes, String actor) {
        StockTransaction tx = new StockTransaction();
        tx.setMaterial(m);
        tx.setType(type);
        tx.setQuantity(qty);
        tx.setBalanceAfter(bal);
        tx.setReferenceNo(blankToNull(ref));
        tx.setNotes(blankToNull(notes));
        tx.setPerformedBy(actor);
        transactions.save(tx);
    }

    private void checkLowStockAlert(Material m) {
        if (m.isLowStock()) {
            notifications.notifyAdmins(NotificationType.LOW_STOCK,
                    "Low stock alert: " + m.getName(),
                    m.getSku() + " is at " + m.getCurrentStock() + " " + m.getUnit() + " (reorder level: " + m.getReorderLevel() + ").",
                    "#/inventory");
        }
    }

    public static MaterialView toMaterialView(Material m) {
        AppUser s = m.getSupplier();
        return new MaterialView(m.getId(), m.getSku(), m.getName(), m.getCategory(), m.getUnit(),
                m.getCurrentStock(), m.getReorderLevel(), m.getUnitPrice(), m.isLowStock(),
                s == null ? null : s.getId(), s == null ? null : (s.getCompanyName() != null ? s.getCompanyName() : s.getFullName()),
                m.getLocation(), m.getDescription(), m.isActive(), m.getCreatedAt());
    }

    public static StockTransactionView toTxView(StockTransaction t) {
        return new StockTransactionView(t.getId(), t.getMaterial().getId(), t.getMaterial().getSku(), t.getMaterial().getName(),
                t.getType().name(), t.getQuantity(), t.getBalanceAfter(), t.getReferenceNo(), t.getNotes(), t.getPerformedBy(), t.getCreatedAt());
    }

    public static PurchaseOrderView toPoView(PurchaseOrder po) {
        AppUser s = po.getSupplier();
        List<PoItemView> items = po.getItems().stream()
                .map(i -> new PoItemView(i.getId(), i.getMaterial() == null ? null : i.getMaterial().getId(),
                        i.getMaterial() == null ? null : i.getMaterial().getSku(),
                        i.getDescription(), i.getQuantity(), i.getUnit(), i.getUnitPrice(), i.getAmount()))
                .toList();
        return new PurchaseOrderView(po.getId(), po.getPoNo(), s.getId(), s.getFullName(), s.getCompanyName(),
                po.getStatus().name(), po.getOrderDate(), po.getExpectedDate(), po.getReceivedDate(),
                po.getTotalAmount(), po.getNotes(), po.getCreatedBy(), items, po.getCreatedAt());
    }

    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
