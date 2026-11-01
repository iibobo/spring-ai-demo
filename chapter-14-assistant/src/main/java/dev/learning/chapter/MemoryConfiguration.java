package dev.learning.chapter;

import org.springframework.ai.chat.memory.*;
import org.springframework.context.annotation.*;

@Configuration
class MemoryConfiguration {
  @Bean
  ChatMemory chatMemory(ChatMemoryRepository repository) {
    return MessageWindowChatMemory.builder()
        .chatMemoryRepository(repository)
        .maxMessages(12)
        .build();
  }
}
