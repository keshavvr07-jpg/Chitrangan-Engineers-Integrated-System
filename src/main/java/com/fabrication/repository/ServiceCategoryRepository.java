package com.fabrication.repository;

import com.fabrication.entity.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {
    List<ServiceCategory> findAllByOrderBySortOrderAscNameAsc();
    List<ServiceCategory> findByActiveTrueOrderBySortOrderAscNameAsc();
    boolean existsBySlug(String slug);
}
