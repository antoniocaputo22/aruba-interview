package it.aruba.receiptservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "receipt_line",
    indexes = @Index(name = "idx_receipt_line_receipt", columnList = "receipt_id"))
@Getter
@Setter
public class ReceiptLine extends CreatedAtEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "id", columnDefinition = "CHAR(36)", updatable = false, nullable = false)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(
      name = "receipt_id",
      nullable = false,
      foreignKey = @ForeignKey(name = "fk_receipt_line_receipt"))
  private Receipt receipt;

  @Column(name = "description", length = 255, nullable = false)
  private String description;

  @Column(name = "quantity", precision = 12, scale = 3, nullable = false)
  private BigDecimal quantity;

  @Column(name = "unit_price", precision = 12, scale = 4, nullable = false)
  private BigDecimal unitPrice;

  @Column(name = "vat_rate", precision = 4, scale = 2, nullable = false)
  private BigDecimal vatRate;

  @Column(name = "subtotal", precision = 12, scale = 2, nullable = false)
  private BigDecimal subtotal;

  @Column(name = "vat_amount", precision = 12, scale = 2, nullable = false)
  private BigDecimal vatAmount;

  @Column(name = "total", precision = 12, scale = 2, nullable = false)
  private BigDecimal total;
}
