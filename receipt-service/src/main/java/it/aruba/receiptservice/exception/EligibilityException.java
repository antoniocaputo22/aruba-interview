package it.aruba.receiptservice.exception;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class EligibilityException extends RuntimeException {
  private UUID entityId;
  private String detail;
}
