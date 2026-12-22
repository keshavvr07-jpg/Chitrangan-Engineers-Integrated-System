package com.fabrication.repository;

import com.fabrication.entity.Invoice;
import com.fabrication.entity.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {
    List<Invoice> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Invoice> findByIdAndCustomerId(Long id, Long customerId);
    long countByStatus(InvoiceStatus status);

    @Query("select coalesce(sum(i.totalAmount), 0) from Invoice i where i.status <> 'CANCELLED'")
    BigDecimal sumTotalBilled();

    @Query("select coalesce(sum(i.paidAmount), 0) from Invoice i where i.status <> 'CANCELLED'")
    BigDecimal sumTotalCollected();

    @Query("select coalesce(sum(i.balanceAmount), 0) from Invoice i where i.status <> 'CANCELLED'")
    BigDecimal sumTotalOutstanding();
}
