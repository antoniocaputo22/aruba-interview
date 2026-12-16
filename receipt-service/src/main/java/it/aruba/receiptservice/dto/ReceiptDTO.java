package it.aruba.receiptservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.aruba.receiptservice.entity.PaymentMethod;
import it.aruba.receiptservice.entity.ReceiptType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@Builder
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
public class ReceiptDTO {

  private UUID id;
  private UUID organizationId;
  private String cashRegisterId;
  private Long receiptNumber;
  private ReceiptType receiptType;
  private PaymentMethod paymentMethod;
  private String customerName;
  private UUID originalReceiptId;
  private BigDecimal subtotal;
  private BigDecimal vatTotal;
  private BigDecimal total;
  private LocalDateTime issuedAt;
  private LocalDateTime createdAt;
  private IdempotencyRecordDTO creationIdempotencyRecord;
  private IdempotencyRecordDTO cancellationIdempotencyRecord;
  private List<ReceiptLineDTO> lines;
  @JsonIgnore
  private boolean created;
}
