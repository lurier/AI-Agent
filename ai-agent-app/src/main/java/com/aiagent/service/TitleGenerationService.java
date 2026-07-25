package com.aiagent.service;

import com.aiagent.entity.ChatSession;
import com.aiagent.repository.ChatSessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TitleGenerationService {

    private static final Logger logger = LoggerFactory.getLogger(TitleGenerationService.class);

    private final ChatClient chatClient;
    private final ChatSessionRepository chatSessionRepository;

    public TitleGenerationService(ChatClient chatClient, ChatSessionRepository chatSessionRepository) {
        this.chatClient = chatClient;
        this.chatSessionRepository = chatSessionRepository;
    }

    @Async
    public void generateTitleAsync(Long sessionId, String userMessage, String aiResponse) {
        try {
            logger.info("开始为会话 {} 生成标题", sessionId);
            
            String title = generateTitle(userMessage, aiResponse);
            
            // 更新会话标题
            ChatSession session = chatSessionRepository.findById(sessionId).orElse(null);
            if (session != null && "新对话".equals(session.getTitle())) {
                session.setTitle(title);
                chatSessionRepository.save(session);
                logger.info("会话 {} 标题已更新为: {}", sessionId, title);
            }
        } catch (Exception e) {
            logger.error("生成标题失败: {}", e.getMessage(), e);
            // 降级处理：使用用户第一条消息的前15个字符作为标题
            fallbackTitle(sessionId, userMessage);
        }
    }

    private String generateTitle(String userMessage, String aiResponse) {
        try {
            String prompt = String.format(
                "请根据以下对话内容，用不超过15个中文字符提炼出一个精准的标题。\n" +
                "要求：\n" +
                "1. 只返回标题，不要任何其他内容\n" +
                "2. 不要包含标点符号\n" +
                "3. 不要包含前缀如\"标题：\"\n" +
                "4. 要能准确反映对话的核心主题\n\n" +
                "用户：%s\n" +
                "助手：%s",
                userMessage.length() > 200 ? userMessage.substring(0, 200) : userMessage,
                aiResponse.length() > 200 ? aiResponse.substring(0, 200) : aiResponse
            );

            String response = chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            // 清理响应，移除所有空白字符和标点
            String title = response.trim()
                    .replaceAll("[，。！？、：；\"\"''【】（）《》「」『』,.!?;:'\"\\[\\](){}<>]", "")
                    .replaceAll("\\s+", "");

            // 确保标题不超过15个字符
            if (title.length() > 15) {
                title = title.substring(0, 15);
            }

            // 如果标题为空或太短，使用降级方案
            if (title.length() < 2) {
                return fallbackTitle(null, userMessage);
            }

            logger.info("成功生成标题: {}", title);
            return title;

        } catch (Exception e) {
            logger.error("调用AI生成标题失败: {}", e.getMessage(), e);
            return fallbackTitle(null, userMessage);
        }
    }

    private String fallbackTitle(Long sessionId, String userMessage) {
        String title;
        if (userMessage.length() > 15) {
            title = userMessage.substring(0, 15);
        } else {
            title = userMessage;
        }
        
        logger.info("使用降级标题: {}", title);
        
        if (sessionId != null) {
            try {
                ChatSession session = chatSessionRepository.findById(sessionId).orElse(null);
                if (session != null && "新对话".equals(session.getTitle())) {
                    session.setTitle(title);
                    chatSessionRepository.save(session);
                }
            } catch (Exception e) {
                logger.error("更新降级标题失败: {}", e.getMessage(), e);
            }
        }
        
        return title;
    }
}
