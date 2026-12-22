package com.fabrication.repository;

import com.fabrication.entity.ServiceItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ServiceItemRepository extends JpaRepository<ServiceItem, Long> {
    List<ServiceItem> findAllByOrderBySortOrderAscNameAsc();
    List<ServiceItem> findByActiveTrueOrderBySortOrderAscNameAsc();
    Optional<ServiceItem> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
