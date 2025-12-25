package com.example.aiquiz;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class ChatClientConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public GeminiChatClient geminiChatClient(RestTemplate restTemplate,
                                             @Value("${groq.api.key}") String apiKey) {
        return new GeminiChatClient(restTemplate, apiKey);
    }
}