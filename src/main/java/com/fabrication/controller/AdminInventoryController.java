package com.fabrication.controller;

import com.fabrication.dto.ExtendedRequests.*;
import com.fabrication.dto.ExtendedViews.*;
import com.fabrication.dto.Views.PageResponse;
import com.fabrication.entity.PurchaseOrderStatus;
import com.fabrication.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

/** Admin endpoints for Inventory, Materials, Stock Transactions, and Purchase Orders. */
@RestController
@RequestMapping("/api/admin")
public class AdminInventoryController {
    private final InventoryService inventory;

    public AdminInventoryController(InventoryService inventory) { this.inventory = inventory; }

    @GetMapping("/inventory/summary")
    public InventorySummary summary() { return inventory.summary(); }

    @GetMapping("/materials")
    public PageResponse<MaterialView> materials(@RequestParam(required = false) String category,
                                                @RequestParam(required = false) Boolean lowStockOnly,
                                                @RequestParam(required = false) String q,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "30") int size) {
        return inventory.searchMaterials(category, lowStockOnly, q, page, size);
    }

    @GetMapping("/materials/all")
    public List<MaterialView> allMaterials() { return inventory.allMaterials(); }

    @PostMapping("/materials")
    @ResponseStatus(HttpStatus.CREATED)
    public MaterialView createMaterial(Principal p, @Valid @RequestBody MaterialRequest r) {
        return inventory.createMaterial(r, p.getName());
    }

    @PutMapping("/materials/{id}")
    public MaterialView updateMaterial(Principal p, @PathVariable Long id, @Valid @RequestBody MaterialRequest r) {
        return inventory.updateMaterial(id, r, p.getName());
    }

    @PostMapping("/materials/{id}/stock")
    public MaterialView adjustStock(Principal p, @PathVariable Long id, @Valid @RequestBody StockAdjustRequest r) {
        return inventory.adjustStock(id, r, p.getName());
    }

    @GetMapping("/materials/{id}/transactions")
    public List<StockTransactionView> materialTransactions(@PathVariable Long id) {
        return inventory.materialTransactions(id);
    }

    @GetMapping("/inventory/transactions")
    public PageResponse<StockTransactionView> transactions(@RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "30") int size) {
        return inventory.listTransactions(page, size);
    }

    @GetMapping("/purchase-orders")
    public PageResponse<PurchaseOrderView> purchaseOrders(@RequestParam(required = false) PurchaseOrderStatus status,
                                                          @RequestParam(required = false) String q,
                                                          @RequestParam(defaultValue = "0") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        return inventory.listPurchaseOrders(status, q, page, size);
    }

    @GetMapping("/purchase-orders/{id}")
    public PurchaseOrderView purchaseOrder(@PathVariable Long id) { return inventory.getPurchaseOrder(id); }

    @PostMapping("/purchase-orders")
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderView createPurchaseOrder(Principal p, @Valid @RequestBody PurchaseOrderRequest r) {
        return inventory.createPurchaseOrder(r, p.getName());
    }

    @PostMapping("/purchase-orders/{id}/receive")
    public PurchaseOrderView receivePurchaseOrder(Principal p, @PathVariable Long id) {
        return inventory.receivePurchaseOrder(id, p.getName());
    }

    @PostMapping("/purchase-orders/{id}/cancel")
    public PurchaseOrderView cancelPurchaseOrder(Principal p, @PathVariable Long id) {
        return inventory.cancelPurchaseOrder(id, p.getName());
    }
}
