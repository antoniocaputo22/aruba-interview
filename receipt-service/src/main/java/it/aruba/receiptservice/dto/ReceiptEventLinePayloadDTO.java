package it.aruba.receiptservice.dto;

import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReceiptEventLinePayloadDTO {
  private String description;
  private BigDecimal quantity;
  private BigDecimal unitPrice;
  private BigDecimal vatRate;
  private BigDecimal subtotal;
  private BigDecimal vatAmount;
  private BigDecimal total;
}
