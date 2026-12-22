package com.fabrication.repository;

import com.fabrication.entity.Project;
import com.fabrication.entity.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long>, JpaSpecificationExecutor<Project> {
    List<Project> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Project> findByIdAndCustomerId(Long id, Long customerId);
    Optional<Project> findByQuotationId(Long quotationId);
    boolean existsByQuotationId(Long quotationId);
    long countByStatusIn(Collection<ProjectStatus> statuses);
    long countByCustomerIdAndStatusIn(Long customerId, Collection<ProjectStatus> statuses);
}
