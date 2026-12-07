package dev.learning.chapter;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile({"chapter-19", "chapter-20"})
class ReportEndpoints {
  private final ReportWorkflow workflow;
  private final ObservationRegistry observations;

  ReportEndpoints(ReportWorkflow workflow, ObservationRegistry observations) {
    this.workflow = workflow;
    this.observations = observations;
  }

  record Start(@NotNull UUID jobId, @NotNull ReportWorkflow.Mode mode,
               @NotBlank @Size(max = 2000) String question, UUID approvalId,
               @Min(1) @Max(20) Integer maxSteps, @Min(1) @Max(600) Integer maxSeconds) {}

  @PostMapping("/reports")
  ReportWorkflow.View start(@RequestAttribute(LabIdentity.USER) String user,
                             @Valid @RequestBody Start request) {
    int steps = request.maxSteps() == null ? 8 : request.maxSteps();
    int seconds = request.maxSeconds() == null ? 120 : request.maxSeconds();
    return workflow.start(user, request.jobId(), request.mode(), request.question(), request.approvalId(),
        steps, seconds);
  }

  @GetMapping("/reports/{id}")
  ReportWorkflow.View get(@RequestAttribute(LabIdentity.USER) String user, @PathVariable UUID id) {
    return workflow.get(user, id);
  }

  @PostMapping("/reports/{id}/advance")
  ReportWorkflow.View advance(@RequestAttribute(LabIdentity.USER) String user, @PathVariable UUID id,
                               @RequestParam(defaultValue = "false") boolean interrupt) {
    return workflow.advance(user, id, interrupt, UUID.randomUUID().toString());
  }

  @PostMapping("/reports/{id}/run")
  ReportWorkflow.View run(@RequestAttribute(LabIdentity.USER) String user, @PathVariable UUID id) {
    String traceId = UUID.randomUUID().toString();
    return Observation.createNotStarted("advanced.report", observations)
        .highCardinalityKeyValue("lab.trace_id", traceId).observe(() -> {
          var result = workflow.advance(user, id, false, traceId);
          while ("ready".equals(result.job().status())) {
            result = workflow.advance(user, id, false, traceId);
          }
          return result;
        });
  }
}
