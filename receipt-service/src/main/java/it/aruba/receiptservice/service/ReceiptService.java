package it.aruba.receiptservice.service;

import it.aruba.receiptservice.dto.ReceiptDTO;
import java.util.UUID;

public interface ReceiptService {
  ReceiptDTO issueReceipt(ReceiptDTO receipt);

  ReceiptDTO cancelReceipt(ReceiptDTO receiptToCancel);

  ReceiptDTO getReceiptById(UUID id);
}
