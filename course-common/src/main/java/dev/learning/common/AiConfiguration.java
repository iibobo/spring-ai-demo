package dev.learning.common;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfiguration {
  @Bean
  ChatClient chatClient(ChatClient.Builder builder) {
    return builder.defaultSystem("你是面向 Java 开发者的学习助手。用中文回答；不确定时明确说明，不编造来源。").build();
  }
}
