package dev.learning.chapter;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile({"chapter-18", "chapter-19", "chapter-20"})
class ProgressEndpoints {
  private final ProgressLab progress;

  ProgressEndpoints(ProgressLab progress) {
    this.progress = progress;
  }

  record Proposal(@NotNull UUID requestId, @NotNull @Min(0) @Max(100) Integer percent) {}

  @GetMapping("/progress/{owner}")
  ProgressLab.Progress get(@RequestAttribute(LabIdentity.USER) String user, @PathVariable String owner) {
    if (!user.equals(owner)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "仅可读取自己的学习进度");
    }
    return progress.get(owner);
  }

  @PostMapping("/progress/actions")
  ProgressLab.Approval propose(@RequestAttribute(LabIdentity.USER) String user,
                               @Valid @RequestBody Proposal request) {
    return progress.propose(user, request.requestId(), request.percent());
  }

  @PostMapping("/progress/actions/{id}/confirm")
  ProgressLab.Approval confirm(@RequestAttribute(LabIdentity.USER) String user, @PathVariable UUID id) {
    return progress.confirm(user, id);
  }

  @PostMapping("/progress/actions/{id}/apply")
  ProgressLab.Approval apply(@RequestAttribute(LabIdentity.USER) String user, @PathVariable UUID id) {
    return progress.apply(user, id);
  }

  @GetMapping("/progress/audit")
  List<ProgressLab.Audit> audit(@RequestAttribute(LabIdentity.USER) String user) {
    return progress.audit(user);
  }
}
