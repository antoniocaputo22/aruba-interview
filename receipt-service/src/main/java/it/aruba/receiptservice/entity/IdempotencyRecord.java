package it.aruba.receiptservice.entity;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "idempotency_record",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_idempotency_operation",
            columnNames = {"organization_id", "operation_type", "idempotency_key"}),
    indexes = @Index(name = "idx_idempotency_receipt", columnList = "receipt_id"))
@Getter
@Setter
public class IdempotencyRecord extends CreatedAtEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "id", columnDefinition = "CHAR(36)", updatable = false, nullable = false)
  private UUID id;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "organization_id", columnDefinition = "CHAR(36)", nullable = false)
  private UUID organizationId;

  @Column(name = "operation_type", length = 30, nullable = false)
  @Enumerated(EnumType.STRING)
  private OperationType operationType;

  @Column(name = "idempotency_key", length = 100, nullable = false)
  private String idempotencyKey;

  @Column(name = "request_hash", columnDefinition = "CHAR(64)", nullable = false)
  private String requestHash;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(
      name = "receipt_id",
      nullable = false,
      foreignKey = @ForeignKey(name = "fk_idempotency_receipt"))
  private Receipt receipt;
}
