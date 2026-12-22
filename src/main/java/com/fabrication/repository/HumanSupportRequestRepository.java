package com.fabrication.repository;

import com.fabrication.entity.HumanSupportRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HumanSupportRequestRepository extends JpaRepository<HumanSupportRequest, Long> {
    List<HumanSupportRequest> findAllByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
