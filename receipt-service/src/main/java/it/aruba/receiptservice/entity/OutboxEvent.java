package it.aruba.receiptservice.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "outbox_event",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_outbox_aggregate_version",
            columnNames = {"aggregate_id", "aggregate_type", "aggregate_version"}),
    indexes = @Index(name = "idx_outbox_pending", columnList = "published_at, next_attempt_at"))
@Getter
@Setter
public class OutboxEvent extends AuditableEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "id", columnDefinition = "CHAR(36)", updatable = false, nullable = false)
  private UUID id;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "aggregate_id", columnDefinition = "CHAR(36)", nullable = false)
  private UUID aggregateId;

  @Column(name = "aggregate_type", length = 255, nullable = false)
  private String aggregateType;

  @Column(name = "aggregate_version", nullable = false)
  private Long aggregateVersion;

  @Column(name = "event_type", length = 255, nullable = false)
  private String eventType;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", columnDefinition = "JSON", nullable = false)
  private JsonNode payload;

  @Column(name = "occurred_at", nullable = false)
  private LocalDateTime occurredAt;

  @Column(name = "published_at")
  private LocalDateTime publishedAt;

  @Column(name = "attempts", nullable = false)
  private Integer attempts = 0;

  @Column(name = "next_attempt_at")
  private LocalDateTime nextAttemptAt;

  @Column(name = "last_error", columnDefinition = "TEXT")
  private String lastError;
}
