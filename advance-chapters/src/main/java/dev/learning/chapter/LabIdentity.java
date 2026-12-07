package dev.learning.chapter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Profile({"chapter-17", "chapter-18", "chapter-19", "chapter-20"})
class LabIdentity extends OncePerRequestFilter {
  static final String USER = "advanced.user";
  private final Map<String, String> credentials;

  LabIdentity(@Value("${advanced.alice-password}") String alice,
              @Value("${advanced.bob-password}") String bob,
              @Value("${advanced.reader-password}") String reader) {
    credentials = Map.of("alice", authorization("alice", alice),
        "bob", authorization("bob", bob), "reader", authorization("reader", reader));
  }

  static String authorization(String user, String password) {
    return "Basic " + Base64.getEncoder()
        .encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return request.getServletPath().startsWith("/actuator/");
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                  FilterChain chain) throws ServletException, IOException {
    var supplied = request.getHeader("Authorization");
    if (supplied != null) {
      boolean mcpRequest = "/mcp".equals(request.getServletPath());
      for (var entry : credentials.entrySet()) {
        if (MessageDigest.isEqual(supplied.getBytes(StandardCharsets.UTF_8),
            entry.getValue().getBytes(StandardCharsets.UTF_8))) {
          if ("reader".equals(entry.getKey()) != mcpRequest) {
            response.sendError(403);
            return;
          }
          request.setAttribute(USER, entry.getKey());
          chain.doFilter(request, response);
          return;
        }
      }
    }
    response.setHeader("WWW-Authenticate", "Basic realm=\"Spring AI local lab\"");
    response.sendError(401);
  }
}
