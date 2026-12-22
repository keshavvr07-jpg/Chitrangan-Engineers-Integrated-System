package com.fabrication.repository;

import com.fabrication.entity.Enquiry;
import com.fabrication.entity.EnquiryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;
import java.util.Optional;

public interface EnquiryRepository extends JpaRepository<Enquiry, Long>, JpaSpecificationExecutor<Enquiry> {
    List<Enquiry> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Enquiry> findByIdAndCustomerId(Long id, Long customerId);
    long countByStatus(EnquiryStatus status);
    long countByCustomerId(Long customerId);
    boolean existsByServicesId(Long serviceId);
}
