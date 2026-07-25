package com.aiagent.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import com.aiagent.dto.MessageDTO;
import com.aiagent.entity.ChatSession;
import com.aiagent.entity.Message;
import com.aiagent.service.ChatHistoryService;
import com.aiagent.service.ChatService;
import java.util.stream.Collectors;

@Controller
public class ChatController {

    private final ChatService chatService;
    private final ChatHistoryService chatHistoryService;

    public ChatController(ChatService chatService, ChatHistoryService chatHistoryService) {
        this.chatService = chatService;
        this.chatHistoryService = chatHistoryService;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @PostMapping("/api/chat")
    @ResponseBody
    public Map<String, Object> chat(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String message = request.get("message");
            String username = request.get("username");
            String sessionIdStr = request.get("sessionId");
            
            System.out.println("收到消息: " + message);
            System.out.println("用户名: " + username);
            System.out.println("会话ID: " + sessionIdStr);
            
            String aiResponse = chatService.chat(message, sessionIdStr);
            
            // 注意：由于我们使用了 Advisors，消息保存已经在 Advisor 中完成
            // 这里不再需要手动保存，避免重复保存
            
            response.put("success", true);
            response.put("message", aiResponse);
            return response;
        } catch (Exception e) {
            System.out.println("ChatController 异常: " + e.getMessage());
            e.printStackTrace();
            response.put("success", false);
            response.put("message", "Error: " + e.getMessage());
            return response;
        }
    }

    @PostMapping("/api/session/create")
    @ResponseBody
    public Map<String, Object> createSession(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String username = request.get("username");
            ChatSession session = chatHistoryService.createSession(username);
            response.put("success", true);
            response.put("sessionId", session.getId());
            response.put("title", session.getTitle());
            return response;
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return response;
        }
    }

    @PostMapping("/api/session/list")
    @ResponseBody
    public Map<String, Object> getSessions(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String username = request.get("username");
            List<ChatSession> sessions = chatHistoryService.getSessionsByUser(username);
            response.put("success", true);
            response.put("sessions", sessions);
            return response;
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return response;
        }
    }

    @PostMapping("/api/session/messages")
    @ResponseBody
    public Map<String, Object> getMessages(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            System.out.println("【获取消息】收到请求: " + request);
            String sessionIdStr = request.get("sessionId");
            System.out.println("【获取消息】sessionId字符串: " + sessionIdStr);
            
            if (sessionIdStr == null || sessionIdStr.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "sessionId不能为空");
                return response;
            }
            
            Long sessionId = Long.parseLong(sessionIdStr.trim());
            System.out.println("【获取消息】sessionId数字: " + sessionId);
            
            List<Message> messages = chatHistoryService.getMessagesBySession(sessionId);
            System.out.println("【获取消息】查询到消息数量: " + (messages != null ? messages.size() : 0));
            
            List<MessageDTO> messageDTOs = messages.stream()
                    .map(msg -> new MessageDTO(
                            msg.getId(),
                            msg.getContent(),
                            msg.getIsUser(),
                            msg.getCreatedAt() != null ? msg.getCreatedAt().toString() : null
                    ))
                    .collect(Collectors.toList());
            
            response.put("success", true);
            response.put("messages", messageDTOs);
            return response;
        } catch (NumberFormatException e) {
            System.out.println("【获取消息】数字格式错误: " + e.getMessage());
            response.put("success", false);
            response.put("message", "sessionId格式错误: " + e.getMessage());
            return response;
        } catch (RuntimeException e) {
            System.out.println("【获取消息】运行时异常: " + e.getMessage());
            e.printStackTrace();
            response.put("success", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "会话不存在或已被删除");
            return response;
        } catch (Exception e) {
            System.out.println("【获取消息】未知异常: " + e.getMessage());
            e.printStackTrace();
            response.put("success", false);
            response.put("message", e.getMessage() != null ? e.getMessage() : "服务器内部错误");
            return response;
        }
    }

    @PostMapping("/api/session/latest")
    @ResponseBody
    public Map<String, Object> getLatestSession(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String username = request.get("username");
            ChatSession session = chatHistoryService.getLatestSession(username);
            response.put("success", true);
            response.put("sessionId", session.getId());
            response.put("title", session.getTitle());
            return response;
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return response;
        }
    }

    @PostMapping("/api/session/delete")
    @ResponseBody
    public Map<String, Object> deleteSession(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Long sessionId = Long.parseLong(request.get("sessionId"));
            chatHistoryService.deleteSession(sessionId);
            response.put("success", true);
            return response;
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return response;
        }
    }
}
