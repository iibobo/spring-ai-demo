package dev.learning.chapter;

import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Profile({"chapter-18", "chapter-19", "chapter-20"})
class ProgressLab {
  private final JdbcClient db;
  private final String chapter;

  ProgressLab(JdbcClient db, Environment env) {
    this.db = db;
    this.chapter = env.getProperty("spring.profiles.active", "chapter-18")
        + env.getProperty("ADVANCED_DB_SUFFIX", "");
  }

  record Progress(int percent, int updates) {}

  record Approval(UUID id, String owner, int percent, boolean confirmed, boolean applied) {}

  record Audit(String event, UUID approval, Instant occurredAt) {}

  @PostConstruct
  void createSchema() {
    db.sql("""
        CREATE TABLE IF NOT EXISTS advanced_progress (
          chapter text NOT NULL, owner text NOT NULL, percent int NOT NULL, updates int NOT NULL,
          PRIMARY KEY (chapter, owner)
        )
        """).update();
    db.sql("""
        CREATE TABLE IF NOT EXISTS advanced_approval (
          chapter text NOT NULL, id uuid NOT NULL, owner text NOT NULL, percent int NOT NULL,
          confirmed boolean NOT NULL DEFAULT false, applied boolean NOT NULL DEFAULT false,
          PRIMARY KEY (chapter, id)
        )
        """).update();
    db.sql("""
        CREATE TABLE IF NOT EXISTS advanced_audit (
          chapter text NOT NULL, owner text NOT NULL, approval uuid NOT NULL, event text NOT NULL,
          occurred_at timestamptz NOT NULL DEFAULT now(),
          PRIMARY KEY (chapter, approval, event)
        )
        """).update();
  }

  Progress get(String owner) {
    return db.sql("""
        SELECT percent, updates FROM advanced_progress WHERE chapter = :chapter AND owner = :owner
        """).param("chapter", chapter).param("owner", owner)
        .query((row, n) -> new Progress(row.getInt(1), row.getInt(2)))
        .optional().orElse(new Progress(0, 0));
  }

  @Transactional
  public Approval propose(String owner, UUID id, int percent) {
    db.sql("""
        INSERT INTO advanced_approval(chapter, id, owner, percent)
        VALUES (:chapter, :id, :owner, :percent) ON CONFLICT DO NOTHING
        """).param("chapter", chapter).param("id", id).param("owner", owner)
        .param("percent", percent).update();
    var existing = approval(owner, id);
    if (existing.percent() != percent) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "请求 ID 已绑定其他操作参数");
    }
    audit(owner, id, "proposed");
    return existing;
  }

  @Transactional
  public Approval confirm(String owner, UUID id) {
    var approval = approval(owner, id);
    db.sql("""
        UPDATE advanced_approval SET confirmed = true WHERE chapter = :chapter AND id = :id
        """).param("chapter", chapter).param("id", id).update();
    audit(owner, id, "confirmed");
    return new Approval(id, owner, approval.percent(), true, approval.applied());
  }

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public Approval apply(String owner, UUID id) {
    var approval = approval(owner, id);
    if (!approval.confirmed()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "动作尚未确认");
    }
    int changed = db.sql("""
        UPDATE advanced_approval SET applied = true
        WHERE chapter = :chapter AND id = :id AND NOT applied
        """).param("chapter", chapter).param("id", id).update();
    if (changed == 1) {
      db.sql("""
          INSERT INTO advanced_progress(chapter, owner, percent, updates)
          VALUES (:chapter, :owner, :percent, 1)
          ON CONFLICT (chapter, owner)
          DO UPDATE SET percent = EXCLUDED.percent, updates = advanced_progress.updates + 1
          """).param("chapter", chapter).param("owner", owner).param("percent", approval.percent()).update();
      audit(owner, id, "applied");
    }
    return new Approval(id, owner, approval.percent(), true, true);
  }

  Approval approval(String owner, UUID id) {
    return db.sql("""
        SELECT percent, confirmed, applied FROM advanced_approval
        WHERE chapter = :chapter AND id = :id AND owner = :owner
        """).param("chapter", chapter).param("id", id).param("owner", owner)
        .query((row, n) -> new Approval(id, owner, row.getInt(1), row.getBoolean(2), row.getBoolean(3)))
        .optional().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "未找到动作"));
  }

  List<Audit> audit(String owner) {
    return db.sql("""
        SELECT event, approval, occurred_at FROM advanced_audit
        WHERE chapter = :chapter AND owner = :owner ORDER BY occurred_at, event
        """).param("chapter", chapter).param("owner", owner)
        .query((row, n) -> new Audit(row.getString(1), row.getObject(2, UUID.class),
            row.getTimestamp(3).toInstant())).list();
  }

  private void audit(String owner, UUID id, String event) {
    db.sql("""
        INSERT INTO advanced_audit(chapter, owner, approval, event)
        VALUES (:chapter, :owner, :id, :event) ON CONFLICT DO NOTHING
        """).param("chapter", chapter).param("owner", owner).param("id", id).param("event", event).update();
  }
}
