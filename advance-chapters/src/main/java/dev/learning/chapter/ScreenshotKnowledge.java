package dev.learning.chapter;

import java.util.Set;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.util.MimeType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("chapter-20")
class ScreenshotKnowledge {
  private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg");
  private final ChatClient vision;
  private final String model;
  private final KnowledgeLab knowledge;

  ScreenshotKnowledge(ChatClient.Builder builder, @Value("${ZHIPU_VISION_MODEL:glm-4.6v}") String model,
                      KnowledgeLab knowledge) {
    this.vision = builder.build();
    this.model = model;
    this.knowledge = knowledge;
  }

  record ScreenshotAnswer(String query, KnowledgeLab.Result result) {}

  @PostMapping(value = "/knowledge/screenshot", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  ScreenshotAnswer search(@RequestParam("image") MultipartFile image) {
    String type = image.getContentType();
    if (type == null || !IMAGE_TYPES.contains(type) || image.isEmpty()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请上传有效的 PNG 或 JPEG 截图");
    }
    String query = vision.prompt().options(OpenAiChatOptions.builder().model(model))
        .user(user -> user.text("提取截图中可用于 Spring AI 资料检索的检索短语，最多 200 字。")
            .media(MimeType.valueOf(type), image.getResource()))
        .call().content();
    if (query == null || query.isBlank() || query.length() > 500) {
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "截图转述为空或超出长度限制");
    }
    return new ScreenshotAnswer(query, knowledge.ask(query, 3, null, KnowledgeLab.Mode.MODULAR));
  }
}
