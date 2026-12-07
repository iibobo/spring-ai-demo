package dev.learning.chapter;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@Validated
@Profile({"chapter-17", "chapter-20"})
class SessionLab {
  private final ChatClient session;
  private final ChatClient window;
  private final List<String> advisorOrder;

  SessionLab(ChatClient.Builder builder) {
    var service = DefaultSessionService.builder()
        .sessionRepository(InMemorySessionRepository.builder().build()).build();
    var advisors = SessionAdvisors.builder(service)
        .compaction(new TurnCountTrigger(2), WindowCompactionStrategy.builder().lastTurns(2).build())
        .asyncCompaction(false)
        .build();
    this.session = builder.clone().defaultAdvisors(advisors).build();
    this.window = builder.clone().defaultAdvisors(MessageChatMemoryAdvisor.builder(
        MessageWindowChatMemory.builder().maxMessages(4).build()).build()).build();
    this.advisorOrder = advisors.stream()
        .sorted(java.util.Comparator.comparingInt(org.springframework.ai.chat.client.advisor.api.Advisor::getOrder))
        .map(a -> a.getName() + " (" + a.getOrder() + ")").toList();
  }

  record Turn(@NotBlank @Size(max = 2000) String question) {}

  @GetMapping("/sessions/advisors")
  List<String> advisors() {
    return advisorOrder;
  }

  @PostMapping("/sessions/{id}/chat")
  Map<String, String> chat(@RequestAttribute(LabIdentity.USER) String user,
                           @PathVariable @Pattern(regexp = "[a-zA-Z0-9_-]{1,60}") String id,
                           @Valid @RequestBody Turn input,
                           @RequestParam(defaultValue = "false") boolean legacy) {
    String key = user + ":" + id;
    var request = legacy
        ? window.prompt().advisors(a -> a.param(ChatMemory.CONVERSATION_ID, key))
        : session.prompt().advisors(SessionAdvisors.session(key));
    return Map.of("answer", request.user(input.question()).call().content());
  }

  @PostMapping(value = "/sessions/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  Flux<String> stream(@RequestAttribute(LabIdentity.USER) String user,
                       @PathVariable @Pattern(regexp = "[a-zA-Z0-9_-]{1,60}") String id,
                       @Valid @RequestBody Turn input) {
    return session.prompt().advisors(SessionAdvisors.session(user + ":" + id))
        .user(input.question()).stream().content();
  }
}
