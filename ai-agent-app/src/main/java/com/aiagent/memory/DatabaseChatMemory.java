package com.aiagent.memory;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

import com.aiagent.service.ChatHistoryService;

@Component
public class DatabaseChatMemory {

    private final ChatHistoryService chatHistoryService;

    public DatabaseChatMemory(ChatHistoryService chatHistoryService) {
        this.chatHistoryService = chatHistoryService;
    }

    public List<Message> get(String conversationId) {
        try {
            Long sessionId = Long.parseLong(conversationId);
            return getMessagesFromDatabase(sessionId);
        } catch (NumberFormatException e) {
            return new ArrayList<>();
        }
    }

    public List<Message> get(String conversationId, int lastN) {
        List<Message> messages = get(conversationId);
        if (lastN > 0 && lastN < messages.size()) {
            return messages.subList(messages.size() - lastN, messages.size());
        }
        return messages;
    }

    public void add(String conversationId, Message message) {
        try {
            Long sessionId = Long.parseLong(conversationId);
            boolean isUser = message.getMessageType() == org.springframework.ai.chat.messages.MessageType.USER;
            chatHistoryService.saveMessage(sessionId, message.getContent(), isUser);
        } catch (NumberFormatException e) {
            // 如果 conversationId 不是有效数字，则不保存
        }
    }

    private List<Message> getMessagesFromDatabase(Long sessionId) {
        List<Message> result = new ArrayList<>();
        List<com.aiagent.entity.Message> dbMessages = chatHistoryService.getMessagesBySession(sessionId);
        
        for (com.aiagent.entity.Message dbMessage : dbMessages) {
            if (dbMessage.getIsUser()) {
                result.add(new UserMessage(dbMessage.getContent()));
            } else {
                result.add(new AssistantMessage(dbMessage.getContent()));
            }
        }
        
        return result;
    }
}
