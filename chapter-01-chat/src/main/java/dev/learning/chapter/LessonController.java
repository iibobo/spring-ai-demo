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

  @PostMapping("/chat")
  public Map<String, Object> chat(@Valid @RequestBody Question input) {
    var response = client.prompt().user(input.question()).call().chatResponse();
    return Map.of(
        "answer",
        response.getResult().getOutput().getText(),
        "usage",
        response.getMetadata().getUsage());
  }
}
