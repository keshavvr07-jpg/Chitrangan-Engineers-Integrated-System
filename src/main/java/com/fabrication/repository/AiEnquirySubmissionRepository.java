package com.fabrication.repository;

import com.fabrication.entity.AiEnquirySubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiEnquirySubmissionRepository extends JpaRepository<AiEnquirySubmission, Long> {
    List<AiEnquirySubmission> findAllByOrderByCreatedAtDesc();
}
