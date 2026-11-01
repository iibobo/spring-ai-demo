package dev.learning.chapter;

import dev.learning.common.*;
import java.util.*;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class StreamingController {
  private final ChatClient client;

  public StreamingController(ChatClient client) {
    this.client = client;
  }

  @GetMapping(value = "/stream", produces = "text/event-stream")
  public reactor.core.publisher.Flux<org.springframework.http.codec.ServerSentEvent<String>> stream(
      @RequestParam String question) {
    if (question.isBlank() || question.length() > 4000)
      throw new org.springframework.web.server.ResponseStatusException(
          org.springframework.http.HttpStatus.BAD_REQUEST, "问题长度须为1至4000");
    return client.prompt().user(question).stream()
        .content()
        .map(t -> org.springframework.http.codec.ServerSentEvent.builder(t).event("token").build())
        .concatWithValues(
            org.springframework.http.codec.ServerSentEvent.builder("").event("done").build())
        .onErrorResume(
            e ->
                reactor.core.publisher.Flux.just(
                    org.springframework.http.codec.ServerSentEvent.builder("流式调用失败，请检查模型配置")
                        .event("failure")
                        .build()));
  }
}
