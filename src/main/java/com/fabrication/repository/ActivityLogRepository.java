package com.fabrication.repository;

import com.fabrication.entity.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findTop12ByOrderByCreatedAtDesc();
    Page<ActivityLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
