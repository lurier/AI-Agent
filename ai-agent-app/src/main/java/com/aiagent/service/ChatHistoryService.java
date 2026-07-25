package com.aiagent.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.aiagent.entity.ChatSession;
import com.aiagent.entity.Message;
import com.aiagent.entity.User;
import com.aiagent.repository.ChatSessionRepository;
import com.aiagent.repository.MessageRepository;
import com.aiagent.repository.UserRepository;

@Service
public class ChatHistoryService {

    private final ChatSessionRepository chatSessionRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;

    public ChatHistoryService(ChatSessionRepository chatSessionRepository, 
                              MessageRepository messageRepository,
                              UserRepository userRepository) {
        this.chatSessionRepository = chatSessionRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
    }

    public ChatSession createSession(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        
        ChatSession session = new ChatSession();
        session.setTitle("新对话");
        session.setUser(user);
        session.setCreatedAt(LocalDateTime.now());
        session.setUpdatedAt(LocalDateTime.now());
        
        return chatSessionRepository.save(session);
    }

    public List<ChatSession> getSessionsByUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        return chatSessionRepository.findByUserOrderByUpdatedAtDesc(user);
    }

    public ChatSession getSessionById(Long sessionId) {
        return chatSessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("会话不存在: " + sessionId));
    }

    @Transactional
    public void saveMessage(Long sessionId, String content, boolean isUser) {
        ChatSession session = getSessionById(sessionId);
        
        Message message = new Message();
        message.setSession(session);
        message.setContent(content);
        message.setIsUser(isUser);
        message.setCreatedAt(LocalDateTime.now());
        
        messageRepository.save(message);
        
        if (isUser) {
            // 只在没有标题时才设置标题（由异步服务生成AI标题后，这里不再覆盖）
            if ("新对话".equals(session.getTitle())) {
                String title = content.length() > 15 ? content.substring(0, 15) : content;
                session.setTitle(title);
            }
            session.setUpdatedAt(LocalDateTime.now());
            chatSessionRepository.save(session);
        }
    }

    public List<Message> getMessagesBySession(Long sessionId) {
        ChatSession session = getSessionById(sessionId);
        return messageRepository.findBySessionOrderByCreatedAtAsc(session);
    }

    @Transactional
    public void deleteSession(Long sessionId) {
        ChatSession session = getSessionById(sessionId);
        messageRepository.deleteBySession(session);
        chatSessionRepository.delete(session);
    }

    public ChatSession getLatestSession(String username) {
        try {
            List<ChatSession> sessions = getSessionsByUser(username);
            if (sessions.isEmpty()) {
                return createSession(username);
            }
            return sessions.get(0);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("用户不存在")) {
                // 自动创建用户
                User user = new User();
                user.setUsername(username);
                user.setPassword("default_password"); // 实际应用中应该使用加密密码
                user.setEmail(username + "@auto-created.local"); // 提供默认邮箱
                user.setCreatedAt(LocalDateTime.now());
                user.setUpdatedAt(LocalDateTime.now());
                userRepository.save(user);
                
                // 重新获取会话
                return createSession(username);
            }
            throw e;
        }
    }
}
