package dev.learning.chapter;

import dev.learning.common.ApiErrors;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(ApiErrors.class)
public class AdvancedApplication {
  public static void main(String[] args) {
    SpringApplication.run(AdvancedApplication.class, args);
  }
}
