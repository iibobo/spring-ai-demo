package dev.learning.common;

import java.util.*;
import org.springframework.ai.tool.annotation.Tool;

public class LearningTools {
  public static final Map<String, String> COURSES =
      Map.of(
          "chat", "第1章：ChatClient → ChatModel，理解单轮请求与 Token 元数据。",
          "rag", "第7章：文档切分 → Embedding → pgvector → 检索 → 带来源回答。",
          "mcp", "第10、11章：Server 暴露工具，Client 通过 Streamable HTTP 发现并调用工具。");

  @Tool(description = "按主题查询真实课程内容。topic 可选 chat、rag、mcp")
  public String course(String topic) {
    return COURSES.getOrDefault(topic.toLowerCase(Locale.ROOT), "没有该课程，请选择 chat、rag、mcp");
  }

  @Tool(description = "读取演示学习进度，仅支持用户 demo；演示数据不是实际学习记录")
  public String progress(String userId) {
    return "demo".equals(userId) ? "演示用户 demo 已完成第1章，下一章是提示词模板。" : "未知用户";
  }
}
