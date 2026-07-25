package com.aiagent.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class DeepSeekChatModel implements ChatModel {

    private static final Logger logger = LoggerFactory.getLogger(DeepSeekChatModel.class);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${spring.ai.deepseek.api-key}")
    private String apiKey;

    @Value("${spring.ai.deepseek.chat.options.model:deepseek-v4-flash}")
    private String model;

    @Value("${spring.ai.deepseek.chat.options.temperature:0.7}")
    private double temperature;

    @Value("${spring.ai.deepseek.chat.options.max-tokens:4096}")
    private int maxTokens;

    public DeepSeekChatModel(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.baseUrl("https://api.deepseek.com/v1").build();
        this.objectMapper = objectMapper;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        try {
            List<Map<String, Object>> messages = new ArrayList<>();

            for (Message message : prompt.getInstructions()) {
                Map<String, Object> msg = new HashMap<>();
                if (message instanceof UserMessage) {
                    msg.put("role", "user");
                } else if (message instanceof AssistantMessage) {
                    msg.put("role", "assistant");
                } else {
                    msg.put("role", "system");
                }
                msg.put("content", message.getContent());
                messages.add(msg);
            }

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", temperature);
            requestBody.put("max_tokens", maxTokens);

            logger.info("DeepSeek 请求: model={}, messages数量={}", model, messages.size());
            String requestJson = objectMapper.writeValueAsString(requestBody);
            logger.info("DeepSeek 请求体: {}", requestJson);

            String response = webClient.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            logger.info("DeepSeek 响应: {}", response);

            Map<String, Object> responseMap = objectMapper.readValue(response, Map.class);
            
            if (responseMap.containsKey("error")) {
                Map<String, Object> errorObj = (Map<String, Object>) responseMap.get("error");
                String errorMsg = errorObj.get("message").toString();
                logger.error("DeepSeek API 返回错误: {}", errorMsg);
                throw new RuntimeException("DeepSeek API 错误: " + errorMsg);
            }

            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseMap.get("choices");
            
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> choice = choices.get(0);
                Map<String, Object> message = (Map<String, Object>) choice.get("message");
                String content = (String) message.get("content");
                
                Generation generation = new Generation(new AssistantMessage(content));
                return new ChatResponse(List.of(generation));
            }

            return new ChatResponse(List.of(new Generation(new AssistantMessage("生成响应失败"))));

        } catch (WebClientResponseException e) {
            String responseBody = e.getResponseBodyAsString();
            logger.error("DeepSeek API HTTP错误: {} - {}", e.getStatusCode(), responseBody);
            System.out.println("=== DeepSeek API 错误详情 ===");
            System.out.println("状态码: " + e.getStatusCode());
            System.out.println("响应体: " + responseBody);
            System.out.println("=== 错误详情结束 ===");
            throw new RuntimeException("DeepSeek API 调用失败: " + e.getStatusCode() + " - " + responseBody, e);
        } catch (Exception e) {
            logger.error("DeepSeek API 调用失败: {}", e.getMessage(), e);
            throw new RuntimeException("DeepSeek API 调用失败: " + e.getMessage(), e);
        }
    }
}