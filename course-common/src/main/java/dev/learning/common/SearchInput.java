package dev.learning.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SearchInput(@NotBlank String question,
                          @Min(1) @Max(10) Integer topK) {
  public SearchInput {
    if (topK == null) {
      topK = 3;
    }
  }
}
