package com.fabrication.repository;

import com.fabrication.entity.PurchaseOrder;
import com.fabrication.entity.PurchaseOrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long>, JpaSpecificationExecutor<PurchaseOrder> {
    List<PurchaseOrder> findBySupplierIdOrderByCreatedAtDesc(Long supplierId);
    Optional<PurchaseOrder> findByIdAndSupplierId(Long id, Long supplierId);
    long countBySupplierId(Long supplierId);
    long countBySupplierIdAndStatus(Long supplierId, PurchaseOrderStatus status);
    long countByStatus(PurchaseOrderStatus status);
}
