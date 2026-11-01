package dev.learning.chapter;

import java.util.Map;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.*;

@Configuration
class ToolConfiguration {
  public static class CourseTools {
    @Tool(description = "查询课程资料，topic 为 chat、rag、mcp")
    public String course(String topic) {
      return Map.of("chat", "第1章学习 ChatClient", "rag", "第7章学习 RAG", "mcp", "第10、11章学习 MCP")
          .getOrDefault(topic, "未找到课程");
    }

    @Tool(description = "读取演示学习进度，userId 仅支持 demo")
    public String progress(String userId) {
      return "demo".equals(userId) ? "演示用户已完成第1章" : "未知用户";
    }
  }

  @Bean
  ToolCallbackProvider tools() {
    return MethodToolCallbackProvider.builder().toolObjects(new CourseTools()).build();
  }
}
