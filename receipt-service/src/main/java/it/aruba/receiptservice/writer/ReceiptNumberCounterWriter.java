package it.aruba.receiptservice.writer;

import it.aruba.receiptservice.repository.ReceiptNumberCounterRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReceiptNumberCounterWriter {
  private final ReceiptNumberCounterRepository repository;

  public void initializeIfAbsent(UUID organizationId, String cashRegisterId) {
    repository.initializeIfAbsent(UUID.randomUUID().toString(), organizationId.toString(), cashRegisterId);
  }

  public void updateLastNumber(UUID counterId, Long number) {
    repository.updateLastNumber(counterId, number);
  }
}
