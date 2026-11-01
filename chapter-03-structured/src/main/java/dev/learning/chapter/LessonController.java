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

  public record StudyPlan(
      @jakarta.validation.constraints.NotBlank String topic,
      @jakarta.validation.constraints.NotEmpty
          List<@jakarta.validation.constraints.NotBlank String> steps,
      @jakarta.validation.constraints.Min(1) int estimatedHours) {}

  @PostMapping("/plan")
  public StudyPlan plan(@Valid @RequestBody Question input) {
    StudyPlan result =
        client.prompt().user("生成学习计划：" + input.question()).call().entity(StudyPlan.class);
    try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
      if (result == null || !factory.getValidator().validate(result).isEmpty())
        throw new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.BAD_GATEWAY, "模型输出不符合业务约束");
    }
    return result;
  }
}
