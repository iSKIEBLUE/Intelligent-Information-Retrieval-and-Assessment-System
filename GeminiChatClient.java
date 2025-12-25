package com.example.aiquiz;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class GeminiChatClient {

    private final RestTemplate restTemplate;
    private final String apiKey;

    private static final String GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions";

    public GeminiChatClient(RestTemplate restTemplate,
                            @Value("${groq.api.key}") String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
    }

    public String generateContent(String prompt) {
        String url = GROQ_API_URL;

        Map<String, Object> body = new HashMap<>();
        body.put("model", "llama-3.3-70b-versatile");  
        body.put("messages", List.of(Map.of("role", "user", "content", prompt)));
        body.put("temperature", 0.7);
        body.put("max_tokens", 1024);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.POST, request, Map.class);
            Map<String, Object> respBody = response.getBody();
            List<Map> choices = (List<Map>) respBody.get("choices");
            return (String) ((Map) choices.get(0).get("message")).get("content");
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}