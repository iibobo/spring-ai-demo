package dev.learning.chapter;

import java.util.List;

final class CourseCorpus {
  private CourseCorpus() {}

  record Passage(String id, String topic, String text) {}

  static final List<Passage> PASSAGES = List.of(
      new Passage("course/chat", "chat",
          "ChatClient 是应用调用入口。通过 prompt().user(...).call().content() 获取文本。ChatModel 适配模型服务。"),
      new Passage("course/rag", "rag",
          "RAG 先把文档切分并生成向量，存入向量库；问答时检索片段，再基于片段生成回答。没有依据时回答不知道。"),
      new Passage("course/memory", "memory",
          "ChatMemory 管理模型上下文。它不是完整聊天历史。conversationId 用于选择会话，不提供身份认证。"),
      new Passage("course/mcp", "mcp",
          "MCP Server 暴露工具，MCP Client 发现并调用工具。这里使用 Streamable HTTP 连接本地服务。"));
}
