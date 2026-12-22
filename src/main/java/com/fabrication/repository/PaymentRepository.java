package com.fabrication.repository;

import com.fabrication.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByInvoiceIdOrderByPaymentDateDescCreatedAtDesc(Long invoiceId);
    Page<Payment> findAllByOrderByPaymentDateDescCreatedAtDesc(Pageable pageable);
}
