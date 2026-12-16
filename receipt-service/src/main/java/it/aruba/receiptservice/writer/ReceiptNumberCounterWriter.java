package it.aruba.receiptservice.writer;

import it.aruba.receiptservice.dto.ReceiptNumberCounterDTO;
import it.aruba.receiptservice.reader.ReceiptNumberCounterReader;
import it.aruba.receiptservice.repository.ReceiptNumberCounterRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReceiptNumberCounterWriter {
  private final ReceiptNumberCounterRepository repository;
  private final ReceiptNumberCounterReader reader;

  public Long nextNumber(UUID organizationId, String cashRegisterId) {
    repository.initializeIfAbsent(UUID.randomUUID().toString(), organizationId.toString(), cashRegisterId);
    ReceiptNumberCounterDTO counter = reader.findForUpdate(organizationId, cashRegisterId);
    Long nextNumber = counter.getLastNumber() + 1;
    repository.updateLastNumber(counter.getId(), nextNumber);
    return nextNumber;
  }
}
