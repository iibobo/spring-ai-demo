package dev.learning.chapter;

import dev.learning.common.*;
import java.util.*;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class VisionController {
  @org.springframework.beans.factory.annotation.Value("${ZHIPU_VISION_MODEL:glm-4.6v}")
  private String visionModel;

  private final ChatClient client;

  public VisionController(ChatClient client) {
    this.client = client;
  }

  @PostMapping(value = "/vision", consumes = "multipart/form-data")
  public String vision(
      @RequestParam("image") org.springframework.web.multipart.MultipartFile image,
      @RequestParam(defaultValue = "请解释这张代码或报错截图，并给出排查步骤") String question) {
    if (image.isEmpty() || !List.of("image/png", "image/jpeg").contains(image.getContentType()))
      throw new org.springframework.web.server.ResponseStatusException(
          org.springframework.http.HttpStatus.BAD_REQUEST, "请上传 PNG 或 JPEG 图片");
    return client
        .prompt()
        .options(org.springframework.ai.openai.OpenAiChatOptions.builder().model(visionModel))
        .user(
            u ->
                u.text(question)
                    .media(
                        org.springframework.util.MimeType.valueOf(image.getContentType()),
                        image.getResource()))
        .call()
        .content();
  }
}
