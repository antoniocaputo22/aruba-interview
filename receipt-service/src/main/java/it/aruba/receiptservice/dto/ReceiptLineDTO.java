package it.aruba.receiptservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDateTime;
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
public class ReceiptLineDTO {

  private UUID id;
  private String description;
  private BigDecimal quantity;
  private BigDecimal unitPrice;
  private BigDecimal vatRate;
  private BigDecimal subtotal;
  private BigDecimal vatAmount;
  private BigDecimal total;
  private LocalDateTime createdAt;
}
