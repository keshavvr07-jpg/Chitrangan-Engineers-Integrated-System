package com.fabrication.repository;

import com.fabrication.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {
    Optional<ChatConversation> findBySessionToken(String sessionToken);
    List<ChatConversation> findByUserIdOrderByLastMessageAtDesc(Long userId);
    List<ChatConversation> findAllByOrderByLastMessageAtDesc();
    long countByCreatedAtAfter(LocalDateTime since);
    void deleteByLastMessageAtBefore(LocalDateTime cutoff);
}
