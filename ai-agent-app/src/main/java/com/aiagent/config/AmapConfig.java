package com.aiagent.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class AmapConfig {

    @Value("${amap.api.key}")
    private String apiKey;

    @Bean
    public WebClient amapWebClient() {
        return WebClient.builder()
                .baseUrl("https://restapi.amap.com")
                .defaultHeader("Accept", "application/json")
                .build();
    }

    public String getApiKey() {
        return apiKey;
    }
}