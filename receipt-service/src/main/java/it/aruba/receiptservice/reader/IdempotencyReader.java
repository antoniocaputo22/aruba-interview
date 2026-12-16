package it.aruba.receiptservice.reader;

import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.entity.OperationType;
import it.aruba.receiptservice.mapper.ReceiptMapper;
import it.aruba.receiptservice.repository.IdempotencyRecordRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class IdempotencyReader {
  private final IdempotencyRecordRepository repository;
  private final ReceiptMapper receiptMapper;

  @Transactional(readOnly = true)
  public Optional<ReceiptDTO> findReceipt(UUID organizationId, OperationType operationType, String key) {
    return repository.findByOrganizationIdAndOperationTypeAndIdempotencyKey(
        organizationId, operationType, key).map(receiptMapper::convertToDTO);
  }
}
