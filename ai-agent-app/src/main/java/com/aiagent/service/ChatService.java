package com.aiagent.service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.aiagent.memory.DatabaseChatMemory;

@Service
public class ChatService {

    @Value("${deepseek.api.key:}")
    private String deepSeekApiKey;

    @Value("${use.deepseek:false}")
    private boolean useDeepSeek;

    private final WeatherService weatherService;
    private final NewsService newsService;
    private final EmployeeQueryService employeeQueryService;
    private final ChatClient chatClient;
    private final DatabaseChatMemory chatMemory;
    private final TitleGenerationService titleGenerationService;

    public ChatService(WeatherService weatherService, NewsService newsService,
                     EmployeeQueryService employeeQueryService,
                     ChatClient chatClient, DatabaseChatMemory chatMemory,
                     TitleGenerationService titleGenerationService) {
        this.weatherService = weatherService;
        this.newsService = newsService;
        this.employeeQueryService = employeeQueryService;
        this.chatClient = chatClient;
        this.chatMemory = chatMemory;
        this.titleGenerationService = titleGenerationService;
    }

    public String chat(String userMessage, String sessionId) {
        String city = extractCity(userMessage);
        System.out.println("提取的城市: " + city);
        System.out.println("用户消息: " + userMessage);
        System.out.println("会话ID: " + sessionId);
        
        if (city != null) {
            System.out.println("开始查询天气...");
            String weatherResponse = weatherService.getWeather(city);
            System.out.println("天气查询结果：" + weatherResponse);
            if (weatherResponse.contains("未找到") || weatherResponse.contains("AP010010")) {
                String errorMsg = "抱歉，暂时无法查询 \"" + city + "\" 的天气信息，可能是因为该城市较小或 API 服务限制。\n\n您可以尝试：\n1. 查询省会城市或大城市（如北京、上海、成都等）\n2. 直接问我其他问题，我也能回答天气相关的知识哦！";
                // 保存天气查询的用户消息和回复
                if (sessionId != null && !sessionId.isEmpty() && !"null".equals(sessionId)) {
                    chatMemory.add(sessionId, new UserMessage(userMessage));
                    chatMemory.add(sessionId, new AssistantMessage(errorMsg));
                }
                return errorMsg;
            }
            // 保存天气查询的用户消息和回复
            if (sessionId != null && !sessionId.isEmpty() && !"null".equals(sessionId)) {
                chatMemory.add(sessionId, new UserMessage(userMessage));
                chatMemory.add(sessionId, new AssistantMessage(weatherResponse));
            }
            return weatherResponse;
        }
        
        // 检查是否是员工查询
        if (isEmployeeQuery(userMessage)) {
            System.out.println("检测到员工查询请求...");
            try {
                String employeeResponse = employeeQueryService.queryByNaturalLanguage(userMessage);
                System.out.println("员工查询结果：" + employeeResponse);
                // 保存员工查询的用户消息和回复
                if (sessionId != null && !sessionId.isEmpty() && !"null".equals(sessionId)) {
                    chatMemory.add(sessionId, new UserMessage(userMessage));
                    chatMemory.add(sessionId, new AssistantMessage(employeeResponse));
                }
                return employeeResponse;
            } catch (Exception e) {
                System.out.println("员工查询失败：" + e.getMessage());
                // 如果查询失败，继续走 AI 对话
            }
        }
        
        String topic = extractNewsTopic(userMessage);
        System.out.println("提取的新闻话题: " + topic);
        if (topic != null) {
            System.out.println("开始查询新闻...");
            String newsResponse = newsService.getNews(topic);
            System.out.println("新闻查询结果: " + newsResponse);
            return newsResponse;
        }
        
        if (userMessage.contains("新闻") || userMessage.contains("资讯") || userMessage.contains("热点")) {
            System.out.println("返回热点新闻...");
            return newsService.getHotNews();
        }
        
        return chatWithSpringAI(userMessage, sessionId);
    }
    
    /**
     * 判断是否是员工查询相关的请求
     */
    private boolean isEmployeeQuery(String message) {
        String lowerMessage = message.toLowerCase();
        
        // 员工查询相关关键词
        String[] employeeKeywords = {
            "员工", "同事", "部门", "岗位", "职位", "薪资", "工资", "薪水",
            "技术部", "销售部", "市场部", "人事部", "财务部",
            "查询", "有多少", "什么人", "是谁", "信息", "名单",
            "入职", "邮箱", "电话", "联系方式",
            "订单", "销售", "业绩", "销售额"
        };
        
        // 检查是否包含员工查询关键词
        for (String keyword : employeeKeywords) {
            if (lowerMessage.contains(keyword)) {
                return true;
            }
        }
        
        // 检查是否是查询数据库相关的请求
        String[] dbQueryKeywords = {
            "数据库", "表", "记录", "统计", "排行", "最高", "最低", "平均",
            "前几", "前几", "哪个部门", "哪个员工", "什么部门"
        };
        
        for (String keyword : dbQueryKeywords) {
            if (lowerMessage.contains(keyword)) {
                return true;
            }
        }
        
        return false;
    }
    
    private String extractNewsTopic(String message) {
        String lowerMessage = message.toLowerCase();
        for (String topic : NewsService.TOPICS) {
            if (lowerMessage.contains(topic.toLowerCase())) {
                return topic;
            }
        }
        return null;
    }
    
    private String extractCity(String message) {
        if (!message.contains("天气")) {
            return null;
        }
        
        Pattern pattern = Pattern.compile("([\\u4e00-\\u9fa5]{2,4})天气");
        Matcher matcher = pattern.matcher(message);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private String chatWithSpringAI(String userMessage, String sessionId) {
        try {
            List<Message> messages = new ArrayList<>();
            boolean isFirstRound = false;
            
            // 如果有会话ID，加载历史消息
            if (sessionId != null && !sessionId.isEmpty() && !"null".equals(sessionId)) {
                List<Message> historyMessages = chatMemory.get(sessionId);
                
                // 检查是否是第一轮对话（历史消息数量为0）
                isFirstRound = historyMessages.isEmpty();
                
                messages.addAll(historyMessages);
            }
            
            // 添加当前用户消息
            UserMessage currentMessage = new UserMessage(userMessage);
            messages.add(currentMessage);
            
            // 构建并发送请求
            String aiResponse = chatClient.prompt()
                    .messages(messages)
                    .call()
                    .content();
            
            // 如果有会话ID，保存新消息到数据库
            if (sessionId != null && !sessionId.isEmpty() && !"null".equals(sessionId)) {
                chatMemory.add(sessionId, currentMessage);
                chatMemory.add(sessionId, new org.springframework.ai.chat.messages.AssistantMessage(aiResponse));
                
                // 如果是第一轮对话，异步生成标题
                if (isFirstRound) {
                    try {
                        Long sessionIdLong = Long.parseLong(sessionId);
                        titleGenerationService.generateTitleAsync(sessionIdLong, userMessage, aiResponse);
                        System.out.println("已触发异步标题生成任务");
                    } catch (NumberFormatException e) {
                        System.out.println("会话ID格式不正确，跳过标题生成: " + sessionId);
                    }
                }
            }
            
            return aiResponse;
        } catch (Exception e) {
            System.out.println("Spring AI 调用失败: " + e.getMessage());
            e.printStackTrace();
            return "AI 服务调用失败：" + e.getMessage();
        }
    }
}
