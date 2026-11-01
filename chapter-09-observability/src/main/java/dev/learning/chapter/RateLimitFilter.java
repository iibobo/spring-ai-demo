package dev.learning.chapter;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class RateLimitFilter extends OncePerRequestFilter {
  private long window = System.nanoTime();
  private int count;

  private synchronized boolean allowed() {
    long now = System.nanoTime();
    if (now - window >= 60_000_000_000L) {
      window = now;
      count = 0;
    }
    return ++count <= 20;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    if ("/chat".equals(request.getServletPath()) && !allowed()) {
      response.setStatus(429);
      response.setHeader("Retry-After", "60");
      response.setContentType("application/json");
      response.getWriter().write("{\"error\":\"每分钟最多20次请求\"}");
      return;
    }
    chain.doFilter(request, response);
  }
}
