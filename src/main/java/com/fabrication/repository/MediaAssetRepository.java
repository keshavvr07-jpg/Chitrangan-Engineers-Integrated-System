package com.fabrication.repository;

import com.fabrication.entity.MediaAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MediaAssetRepository extends JpaRepository<MediaAsset, Long> {
    List<MediaAsset> findAllByOrderByCreatedAtDesc();
    List<MediaAsset> findBySectionTagOrderByCreatedAtDesc(String sectionTag);
}
