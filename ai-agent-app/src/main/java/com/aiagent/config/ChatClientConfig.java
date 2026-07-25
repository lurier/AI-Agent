package com.aiagent.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.aiagent.model.DeepSeekChatModel;

@Configuration
public class ChatClientConfig {

    @Value("${use.deepseek:false}")
    private boolean useDeepSeek;

    @Bean
    @Primary
    public ChatClient chatClient(@Qualifier("ollamaChatModel") OllamaChatModel ollamaChatModel, 
                                  @Qualifier("deepSeekChatModel") DeepSeekChatModel deepSeekChatModel) {
        ChatModel chatModel = useDeepSeek ? deepSeekChatModel : ollamaChatModel;
        return ChatClient.create(chatModel);
    }
}
