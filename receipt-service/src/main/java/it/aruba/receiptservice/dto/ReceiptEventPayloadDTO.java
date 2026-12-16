package it.aruba.receiptservice.dto;

import it.aruba.receiptservice.entity.PaymentMethod;
import it.aruba.receiptservice.entity.ReceiptType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReceiptEventPayloadDTO {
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
  private List<ReceiptEventLinePayloadDTO> lines;
}
