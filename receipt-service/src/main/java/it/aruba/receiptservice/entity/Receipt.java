package it.aruba.receiptservice.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "receipt",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_receipt_number",
          columnNames = {"organization_id", "cash_register_id", "receipt_number"}),
      @UniqueConstraint(name = "uk_receipt_original", columnNames = "original_receipt_id")
    },
    indexes = {
      @Index(name = "idx_receipt_organization_issued", columnList = "organization_id, issued_at")
    })
@Getter
@Setter
public class Receipt extends CreatedAtEntity {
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

  @Column(name = "receipt_number", nullable = false)
  private Long receiptNumber;

  @Column(name = "receipt_type", length = 20, nullable = false)
  @Enumerated(EnumType.STRING)
  private ReceiptType receiptType;

  @Column(name = "payment_method", length = 20, nullable = false)
  @Enumerated(EnumType.STRING)
  private PaymentMethod paymentMethod;

  @Column(name = "customer_name", length = 150)
  private String customerName;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "original_receipt_id", foreignKey = @ForeignKey(name = "fk_receipt_original"))
  private Receipt originalReceipt;

  @Column(name = "subtotal", precision = 12, scale = 2, nullable = false)
  private BigDecimal subtotal;

  @Column(name = "vat_total", precision = 12, scale = 2, nullable = false)
  private BigDecimal vatTotal;

  @Column(name = "total", precision = 12, scale = 2, nullable = false)
  private BigDecimal total;

  @Column(name = "issued_at", nullable = false)
  private LocalDateTime issuedAt;

  @OneToMany(mappedBy = "receipt", fetch = FetchType.LAZY)
  private List<ReceiptLine> lines;

  @OneToMany(mappedBy = "receipt", fetch = FetchType.LAZY)
  private List<IdempotencyRecord> idempotencyRecords;
}
