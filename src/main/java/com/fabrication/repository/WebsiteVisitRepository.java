package com.fabrication.repository;

import com.fabrication.entity.WebsiteVisit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface WebsiteVisitRepository extends JpaRepository<WebsiteVisit, Long> {
    long countByVisitedAtBetween(LocalDateTime from, LocalDateTime to);
    List<WebsiteVisit> findByVisitedAtBetween(LocalDateTime from, LocalDateTime to);
}
