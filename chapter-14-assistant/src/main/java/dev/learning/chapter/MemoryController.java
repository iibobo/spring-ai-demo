package dev.learning.chapter;

import dev.learning.common.Question;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.EventFilter;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.web.bind.annotation.*;

@RestController
class MemoryController {
  private final ChatClient client;
  private final SessionService sessions;

  MemoryController(ChatClient.Builder builder, SessionService sessions) {
    this.sessions = sessions;
    this.client =
        builder
            .defaultSystem("你是中文 Java 学习助手。")
            .defaultAdvisors(SessionAdvisors.builder(sessions)
                .memory(advisor -> advisor.eventFilter(EventFilter.lastN(12)))
                .build())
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
            .advisors(SessionAdvisors.session(id))
            .call()
            .content());
  }

  @DeleteMapping("/conversations/{id}")
  void clear(@PathVariable String id) {
    sessions.delete(id);
  }
}
