package dev.learning.chapter;

import dev.learning.common.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class LessonController {
  private final ChatClient client;

  public LessonController(ChatClient client) {
    this.client = client;
  }

  public record Explain(
      @jakarta.validation.constraints.NotBlank String topic,
      @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(5) int level) {}

  @PostMapping("/explain")
  public String explain(@Valid @RequestBody Explain input) {
    return client
        .prompt()
        .user(
            u ->
                u.text("面向熟悉 Java 的开发者，解释 {topic}。难度 {level}/5；包含定义、Java 示例和一个自测题。")
                    .param("topic", input.topic())
                    .param("level", input.level()))
        .call()
        .content();
  }
}
