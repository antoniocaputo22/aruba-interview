package it.aruba.receiptservice.exception;

import java.util.UUID;
import lombok.Getter;

@Getter
public class ReceiptNotFoundException extends RuntimeException {
  private final UUID receiptId;

  public ReceiptNotFoundException(UUID receiptId) {
    super("Receipt with id " + receiptId + " was not found.");
    this.receiptId = receiptId;
  }
}
