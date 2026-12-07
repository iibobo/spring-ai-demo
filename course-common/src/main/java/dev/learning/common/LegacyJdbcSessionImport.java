package dev.learning.common;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.session.CreateSessionRequest;
import org.springframework.ai.session.SessionService;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Imports the old JDBC context window once per PostgreSQL database schema. */
public class LegacyJdbcSessionImport implements InitializingBean {
  private final JdbcClient jdbc;
  private final SessionService sessions;
  private final TransactionTemplate transaction;

  public LegacyJdbcSessionImport(JdbcClient jdbc, SessionService sessions,
                                 PlatformTransactionManager transactionManager) {
    this.jdbc = jdbc;
    this.sessions = sessions;
    this.transaction = new TransactionTemplate(transactionManager);
  }

  @Override
  public void afterPropertiesSet() {
    transaction.executeWithoutResult(status -> importSessions());
  }

  private void importSessions() {
    // Both JDBC chapters can use the same database. Serialize the import and its marker.
    jdbc.sql("SELECT pg_advisory_xact_lock(2100050814)").query((row, n) -> true).single();
    boolean legacyExists = jdbc.sql("""
        SELECT to_regclass(format('%I.%I', current_schema(), 'spring_ai_chat_memory')) IS NOT NULL
        """)
        .query(Boolean.class).single();
    if (!legacyExists) {
      return;
    }
    jdbc.sql("CREATE TABLE IF NOT EXISTS course_session_migration (migration text PRIMARY KEY)").update();
    int claimed = jdbc.sql("""
        INSERT INTO course_session_migration(migration) VALUES ('chat-memory-to-session-v1')
        ON CONFLICT DO NOTHING
        """).update();
    if (claimed == 0) {
      return;
    }

    var ids = jdbc.sql("""
        SELECT DISTINCT conversation_id FROM spring_ai_chat_memory
        WHERE type IN ('SYSTEM', 'USER', 'ASSISTANT')
        """).query(String.class).list();
    for (String id : ids) {
      if (sessions.findById(id) != null) {
        continue;
      }
      var messages = jdbc.sql("""
          SELECT type, content FROM spring_ai_chat_memory
          WHERE conversation_id = :id AND type IN ('SYSTEM', 'USER', 'ASSISTANT')
          ORDER BY sequence_id
          """).param("id", id).query((row, n) -> message(row.getString(1), row.getString(2))).list();
      if (!messages.isEmpty()) {
        sessions.create(CreateSessionRequest.builder().id(id).build());
        for (Message message : messages) {
          sessions.appendMessage(id, message);
        }
      }
    }
  }

  private static Message message(String type, String text) {
    return switch (type) {
      case "SYSTEM" -> new SystemMessage(text);
      case "USER" -> new UserMessage(text);
      case "ASSISTANT" -> new AssistantMessage(text);
      default -> throw new IllegalArgumentException("Unsupported legacy message type: " + type);
    };
  }
}
