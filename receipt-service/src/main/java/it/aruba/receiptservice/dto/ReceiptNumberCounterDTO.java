package it.aruba.receiptservice.dto;

import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ReceiptNumberCounterDTO {
  private UUID id;
  private Long lastNumber;
}
