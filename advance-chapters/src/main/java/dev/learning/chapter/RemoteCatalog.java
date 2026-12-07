package dev.learning.chapter;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

@Component
@Profile({"chapter-18", "chapter-20"})
class RemoteCatalog {
  private final Environment environment;
  private final String baseUrl;
  private final String password;

  RemoteCatalog(Environment environment, @Value("${ADVANCED_MCP_BASE_URL:}") String baseUrl,
                @Value("${advanced.reader-password}") String password) {
    this.environment = environment;
    this.baseUrl = baseUrl;
    this.password = password;
  }

  String lookup(String topic) {
    String uri = baseUrl.isBlank()
        ? "http://127.0.0.1:" + environment.getRequiredProperty("local.server.port") : baseUrl;
    var transport = HttpClientStreamableHttpTransport.builder(uri)
        .endpoint("/mcp").openConnectionOnStartup(false)
        .connectTimeout(Duration.ofSeconds(1))
        .requestBuilder(HttpRequest.newBuilder()
            .header("Authorization", LabIdentity.authorization("reader", password)))
        .build();
    try (var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(2)).build()) {
      client.initialize();
      var request = McpSchema.CallToolRequest.builder("course_catalog")
          .arguments(Map.of("topic", topic)).build();
      var reply = client.callTool(request);
      if (!Boolean.TRUE.equals(reply.isError()) && reply.content().getFirst() instanceof McpSchema.TextContent text) {
        return text.text();
      }
      throw new IllegalStateException("MCP 工具返回错误");
    }
  }
}
