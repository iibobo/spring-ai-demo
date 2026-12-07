package dev.learning.chapter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class LabFaults {
  private final boolean enabled;

  LabFaults(@Value("${advanced.lab-faults}") boolean enabled) {
    this.enabled = enabled;
  }

  void interrupt(boolean requested, String point) {
    checkEnabled(requested);
    if (requested) {
      throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, point);
    }
  }

  void checkEnabled(boolean requested) {
    if (requested && !enabled) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "本地故障实验未启用");
    }
  }
}
