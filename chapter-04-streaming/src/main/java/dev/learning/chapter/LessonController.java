package dev.learning.chapter;

import dev.learning.common.*;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class LessonController {
  private final ChatClient client;

  public LessonController(ChatClient client) {
    this.client = client;
  }

  @GetMapping(value = "/stream", produces = "text/event-stream")
  public Flux<ServerSentEvent<String>> stream(
      @RequestParam String question) {
    if (question.isBlank() || question.length() > 4000)
      throw new org.springframework.web.server.ResponseStatusException(
          org.springframework.http.HttpStatus.BAD_REQUEST, "问题长度须为1至4000");
    return Flux.defer(() -> {
          // GLM 等推理模型先输出 reasoningContent；content() 会丢弃这些阶段的进度。
          var thinkingReported = new java.util.concurrent.atomic.AtomicBoolean();
          return client.prompt().user(question).stream().chatResponse()
              .concatMap(response -> {
                if (response.getResult() == null) return Flux.<ServerSentEvent<String>>empty();
                var output = response.getResult().getOutput();
                String text = output.getText();
                if (text != null && !text.isEmpty()) {
                  return Flux.just(ServerSentEvent.builder(text).event("token").build());
                }
                Object reasoning = output.getMetadata().get("reasoningContent");
                if (reasoning instanceof String value && !value.isEmpty()
                    && thinkingReported.compareAndSet(false, true)) {
                  return Flux.just(ServerSentEvent.builder("模型正在思考，等待正文…")
                      .event("status").build());
                }
                return Flux.<ServerSentEvent<String>>empty();
              });
        })
        .startWith(ServerSentEvent.builder("已连接，等待模型响应…").event("status").build())
        .concatWithValues(
            ServerSentEvent.builder("").event("done").build())
        .onErrorResume(
            e ->
                reactor.core.publisher.Flux.just(
                    ServerSentEvent.builder("生成失败或超时，请重试或检查模型配置")
                        .event("failure")
                        .build()));
  }
}
