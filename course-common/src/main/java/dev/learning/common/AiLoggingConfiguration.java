package dev.learning.common;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.Buffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientBuilderCustomizer;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.openai.http.okhttp.OpenAiHttpClientBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/** 所有章节共享的教学日志：Advisor 层观察提示词，HTTP 层核对最终序列化参数。 */
@Configuration(proxyBeanMethods = false)
public class AiLoggingConfiguration {

  @Bean
  ChatClientBuilderCustomizer aiPromptLoggingCustomizer() {
    // 应用于每次注入的 Builder，包括会话章节单独 build() 的客户端。
    // 尽量在记忆等 Advisor 补充上下文后观察；最终请求仍以 HTTP JSON 为准。
    return builder ->
        builder.defaultAdvisors(new SimpleLoggerAdvisor(Ordered.LOWEST_PRECEDENCE - 1));
  }

  @Bean
  OpenAiHttpClientBuilderCustomizer aiHttpLoggingCustomizer() {
    return builder -> builder.interceptor(new ModelHttpLoggingInterceptor());
  }

  static final class ModelHttpLoggingInterceptor implements Interceptor {
    private static final Logger log = LoggerFactory.getLogger("dev.learning.ai.http");
    private static final long MAX_BODY_BYTES = 64 * 1024;

    @Override
    public Response intercept(Chain chain) throws IOException {
      if (!log.isDebugEnabled()) {
        return chain.proceed(chain.request());
      }

      Request request = chain.request();
      // URL 不输出 user-info/query/fragment；不记录请求头（包括 Authorization）。
      String url = request.url().newBuilder().username("").password("").query(null).fragment(null).build().toString();
      log.debug("LLM HTTP request: {} {}", request.method(), url);
      logBody(request.body());

      long start = System.nanoTime();
      try {
        Response response = chain.proceed(request);
        log.debug("LLM HTTP response: status={}, elapsedMs={}", response.code(), elapsedMs(start));
        // 不读取响应体，避免提前消费 SSE。响应内容由 SimpleLoggerAdvisor 记录。
        return response;
      } catch (IOException error) {
        log.debug("LLM HTTP failure: type={}, elapsedMs={}", error.getClass().getSimpleName(), elapsedMs(start));
        throw error;
      }
    }

    private void logBody(RequestBody body) {
      if (body == null) {
        return;
      }
      if (body.isOneShot() || body.isDuplex()) {
        log.debug("LLM request body skipped: one-shot or duplex");
        return;
      }
      if (body.contentType() == null || !body.contentType().subtype().contains("json")) {
        log.debug("LLM request body skipped: non-JSON");
        return;
      }
      try (Buffer buffer = new Buffer()) {
        body.writeTo(buffer);
        long size = buffer.size();
        String json = buffer.readUtf8(Math.min(size, MAX_BODY_BYTES));
        log.debug("LLM request JSON ({} bytes):\n{}{}", size, json,
            size > MAX_BODY_BYTES ? "\n[truncated after 65536 bytes]" : "");
      } catch (IOException error) {
        // 记录失败不能阻止原请求正常发送。
        log.debug("LLM request body unavailable: {}", error.getClass().getSimpleName());
      }
    }

    private long elapsedMs(long start) {
      return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
    }
  }
}
