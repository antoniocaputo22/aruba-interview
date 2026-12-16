package it.aruba.receiptservice.service;

import it.aruba.receiptservice.dto.ReceiptDTO;

public interface ReceiptOutboxService {
  void createIssuedEvent(ReceiptDTO receipt);
  void createCancelledEvent(ReceiptDTO receipt);
}
