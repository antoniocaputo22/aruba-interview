package it.aruba.receiptservice.service;

import it.aruba.receiptservice.dto.ReceiptDTO;

public interface ReceiptPersistenceService {
  ReceiptDTO persist(ReceiptDTO request);
}
