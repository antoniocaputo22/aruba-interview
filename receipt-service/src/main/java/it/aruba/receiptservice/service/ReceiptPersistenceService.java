package it.aruba.receiptservice.service;

import it.aruba.receiptservice.dto.ReceiptDTO;

public interface ReceiptPersistenceService {
  ReceiptDTO persist(ReceiptDTO request);

  ReceiptDTO persistCancellation(ReceiptDTO request);

  ReceiptDTO persistCancellationIdempotency(ReceiptDTO cancellation, ReceiptDTO keyRequest);
}
