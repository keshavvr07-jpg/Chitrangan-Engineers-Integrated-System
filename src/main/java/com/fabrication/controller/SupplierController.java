package com.fabrication.controller;

import com.fabrication.dto.ExtendedViews.PurchaseOrderView;
import com.fabrication.dto.ExtendedViews.SupplierDashboard;
import com.fabrication.service.InventoryService;
import com.fabrication.service.StaffService;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/** Supplier portal endpoints: strictly scoped to the signed-in supplier's own purchase orders. */
@RestController
@RequestMapping("/api/supplier")
public class SupplierController {
    private final StaffService staff;
    private final InventoryService inventory;

    public SupplierController(StaffService staff, InventoryService inventory) {
        this.staff = staff; this.inventory = inventory;
    }

    @GetMapping("/dashboard")
    public SupplierDashboard dashboard(Principal p) { return staff.supplierDashboard(p.getName(), inventory); }

    @GetMapping("/purchase-orders")
    public List<PurchaseOrderView> orders(Principal p) { return inventory.listOrdersForSupplier(p.getName()); }

    @GetMapping("/purchase-orders/{id}")
    public PurchaseOrderView order(Principal p, @PathVariable Long id) { return inventory.getOrderForSupplier(p.getName(), id); }
}
