package com.example.aiquiz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class AiquizApplication 
{
    public static void main(String[] args) 
    {
        ConfigurableApplicationContext context = SpringApplication.run(AiquizApplication.class, args);
        GeminiChatClient client = context.getBean(GeminiChatClient.class);
        System.out.println("Launching Elysium...");
        AiSearchQuizGUI.launchApp(client);
    }
}