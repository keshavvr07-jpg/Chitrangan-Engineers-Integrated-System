package com.fabrication.repository;

import com.fabrication.entity.GalleryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GalleryItemRepository extends JpaRepository<GalleryItem, Long> {
    List<GalleryItem> findByPublishedTrueOrderByFeaturedDescCreatedAtDesc();
    List<GalleryItem> findAllByOrderByCreatedAtDesc();
}
