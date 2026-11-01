package dev.learning.chapter;

import dev.learning.common.Question;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.web.bind.annotation.*;

@org.springframework.context.annotation.Profile("mcp")
@RestController
class McpController {
  private final ChatClient client;
  private final ToolCallbackProvider tools;

  McpController(ChatClient client, ToolCallbackProvider tools) {
    this.client = client;
    this.tools = tools;
  }

  @GetMapping("/mcp/tools")
  List<String> list() {
    return Arrays.stream(tools.getToolCallbacks()).map(t -> t.getToolDefinition().name()).toList();
  }

  @PostMapping("/mcp/chat")
  String chat(@Valid @RequestBody Question q) {
    return client
        .prompt()
        .user(q.question())
        .toolCallbacks(tools.getToolCallbacks())
        .call()
        .content();
  }
}
