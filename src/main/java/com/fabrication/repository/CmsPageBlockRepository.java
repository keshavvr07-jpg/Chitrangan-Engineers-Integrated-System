package com.fabrication.repository;

import com.fabrication.entity.CmsPageBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CmsPageBlockRepository extends JpaRepository<CmsPageBlock, Long> {
    Optional<CmsPageBlock> findByBlockKey(String blockKey);
}
