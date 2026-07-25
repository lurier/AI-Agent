package com.aiagent.repository;

import com.aiagent.entity.Message;
import com.aiagent.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findBySessionOrderByCreatedAtAsc(ChatSession session);
    void deleteBySession(ChatSession session);
}
