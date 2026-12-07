package dev.learning.chapter;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile({"chapter-15", "chapter-16", "chapter-20"})
class KnowledgeEndpoints {
  private final KnowledgeLab knowledge;

  KnowledgeEndpoints(KnowledgeLab knowledge) {
    this.knowledge = knowledge;
  }

  record Ask(@NotBlank @Size(max = 2000) String question, @Min(1) @Max(10) Integer topK,
             @Pattern(regexp = "chat|rag|memory|mcp") String topic) {}

  record Publish(@Size(min = 1, max = 10000) String ragText, Boolean interrupt) {}

  @PostMapping("/knowledge/ingest")
  KnowledgeLab.Revision ingest(@Valid @RequestBody(required = false) Publish revision) {
    if (revision != null && revision.ragText() != null && revision.ragText().isBlank()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "资料不能为空");
    }
    return revision == null ? knowledge.publish(null, false)
        : knowledge.publish(revision.ragText(), Boolean.TRUE.equals(revision.interrupt()));
  }

  @PostMapping("/knowledge/ask")
  KnowledgeLab.Result baseline(@Valid @RequestBody Ask ask) {
    return run(ask, KnowledgeLab.Mode.BASELINE);
  }

  KnowledgeLab.Result run(Ask ask, KnowledgeLab.Mode mode) {
    return knowledge.ask(ask.question(), ask.topK() == null ? 3 : ask.topK(), ask.topic(), mode);
  }
}

@RestController
@Profile({"chapter-16", "chapter-20"})
class ModularKnowledgeEndpoints {
  private final KnowledgeEndpoints baseline;

  ModularKnowledgeEndpoints(KnowledgeEndpoints baseline) {
    this.baseline = baseline;
  }

  @PostMapping("/knowledge/modular")
  KnowledgeLab.Result modular(@Valid @RequestBody KnowledgeEndpoints.Ask ask,
                              @RequestParam(defaultValue = "false") boolean rewrite) {
    return baseline.run(ask, rewrite ? KnowledgeLab.Mode.REWRITE : KnowledgeLab.Mode.MODULAR);
  }
}
