package it.aruba.receiptservice.reader;

import it.aruba.receiptservice.dto.ReceiptNumberCounterDTO;
import it.aruba.receiptservice.repository.ReceiptNumberCounterRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReceiptNumberCounterReader {
  private final ReceiptNumberCounterRepository repository;

  public ReceiptNumberCounterDTO findForUpdate(UUID organizationId, String cashRegisterId) {
    return repository.findByOrganizationAndCashRegisterForUpdate(organizationId, cashRegisterId)
        .map(counter -> ReceiptNumberCounterDTO.builder()
            .id(counter.getId()).lastNumber(counter.getLastNumber()).build())
        .orElseThrow(() -> new IllegalStateException("Receipt number counter was not initialized for the register"));
  }
}
