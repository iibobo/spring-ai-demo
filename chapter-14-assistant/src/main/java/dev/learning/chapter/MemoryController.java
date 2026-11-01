package dev.learning.chapter;

import dev.learning.common.Question;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.web.bind.annotation.*;

@RestController
class MemoryController {
  private final ChatClient client;
  private final ChatMemory memory;

  MemoryController(ChatClient.Builder builder, ChatMemory memory) {
    this.memory = memory;
    this.client =
        builder
            .defaultSystem("你是中文 Java 学习助手。")
            .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
            .build();
  }

  @PostMapping("/conversations/{id}/chat")
  Map<String, String> chat(@PathVariable String id, @Valid @RequestBody Question q) {
    return Map.of(
        "answer",
        client
            .prompt()
            .user(q.question())
            .tools(new dev.learning.common.LearningTools())
            .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, id))
            .call()
            .content());
  }

  @DeleteMapping("/conversations/{id}")
  void clear(@PathVariable String id) {
    memory.clear(id);
  }
}
