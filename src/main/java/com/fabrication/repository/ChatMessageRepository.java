package com.fabrication.repository;

import com.fabrication.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);
    List<ChatMessage> findByUnansweredTrueOrderByCreatedAtDesc();
    List<ChatMessage> findAllByOrderByCreatedAtDesc();
    void deleteByConversationId(Long conversationId);
}
