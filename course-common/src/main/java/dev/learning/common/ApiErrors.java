package dev.learning.common;

import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiErrors {
  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException e) {
    return problem(400, "请求参数不合法");
  }

  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<ProblemDetail> status(ResponseStatusException e) {
    return problem(e.getStatusCode().value(), e.getReason());
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ProblemDetail> upstream(Exception e) {
    // 不把上游响应、密钥或用户提示词回传给调用方。
    return problem(502, "调用失败，请检查服务端配置、模型权限、配额或配套服务");
  }

  private ResponseEntity<ProblemDetail> problem(int status, String detail) {
    return ResponseEntity.status(status)
        .body(ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), detail));
  }
}
