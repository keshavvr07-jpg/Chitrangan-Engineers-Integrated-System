package com.fabrication.repository;

import com.fabrication.entity.AiKnowledgeSource;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AiKnowledgeSourceRepository extends JpaRepository<AiKnowledgeSource, Long> {
    List<AiKnowledgeSource> findByActiveTrueOrderByUpdatedAtDesc();
    List<AiKnowledgeSource> findAllByOrderByUpdatedAtDesc();
}
