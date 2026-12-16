package it.aruba.receiptservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "receipt_number_counter",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_receipt_counter_register",
            columnNames = {"organization_id", "cash_register_id"}))
@Getter
@Setter
public class ReceiptNumberCounter extends AuditableEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "id", columnDefinition = "CHAR(36)", updatable = false, nullable = false)
  private UUID id;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "organization_id", columnDefinition = "CHAR(36)", nullable = false)
  private UUID organizationId;

  @Column(name = "cash_register_id", length = 50, nullable = false)
  private String cashRegisterId;

  @Column(name = "last_number", nullable = false)
  private Long lastNumber;
}
