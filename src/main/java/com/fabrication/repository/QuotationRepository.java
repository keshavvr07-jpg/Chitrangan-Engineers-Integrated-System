package com.fabrication.repository;

import com.fabrication.entity.Quotation;
import com.fabrication.entity.QuotationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    List<Quotation> findByEnquiryIdOrderByRevisionNoDesc(Long enquiryId);
    List<Quotation> findByEnquiryIdAndStatusNotOrderByRevisionNoDesc(Long enquiryId, QuotationStatus status);
    Optional<Quotation> findByIdAndEnquiryCustomerId(Long id, Long customerId);
    long countByStatus(QuotationStatus status);
    List<Quotation> findByEnquiryCustomerIdAndStatus(Long customerId, QuotationStatus status);
    @Query("select max(q.revisionNo) from Quotation q where q.enquiry.id = :enquiryId")
    Integer maxRevision(@Param("enquiryId") Long enquiryId);
}
