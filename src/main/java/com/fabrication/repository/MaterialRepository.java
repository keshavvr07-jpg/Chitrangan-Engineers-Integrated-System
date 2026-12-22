package com.fabrication.repository;

import com.fabrication.entity.Material;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MaterialRepository extends JpaRepository<Material, Long>, JpaSpecificationExecutor<Material> {
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    @Query("select m from Material m where m.active = true and m.currentStock <= m.reorderLevel order by m.name asc")
    List<Material> findLowStock();

    @Query("select count(m) from Material m where m.active = true and m.currentStock <= m.reorderLevel")
    long countLowStock();

    long countByActiveTrue();
}
