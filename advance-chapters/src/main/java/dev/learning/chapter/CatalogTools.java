package dev.learning.chapter;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile({"chapter-18", "chapter-20"})
class CatalogTools {
  @Bean
  ToolCallbackProvider catalog() {
    return MethodToolCallbackProvider.builder().toolObjects(new CourseCatalog()).build();
  }

  public static class CourseCatalog {
    @Tool(name = "course_catalog", description = "查询公开课程资料。topic 为 chat、rag、memory 或 mcp。")
    public String lookup(String topic) {
      return CourseCorpus.PASSAGES.stream().filter(p -> p.topic().equals(topic))
          .map(CourseCorpus.Passage::text).findFirst().orElse("未找到课程");
    }
  }
}
