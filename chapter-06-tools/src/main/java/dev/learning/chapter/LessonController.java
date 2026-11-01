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

  @PostMapping("/tools/chat")
  public String chat(@Valid @RequestBody Question input) {
    return client.prompt().user(input.question()).tools(new LearningTools()).call().content();
  }
}
