package it.aruba.receiptservice.writer;

import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.entity.OperationType;
import it.aruba.receiptservice.mapper.IdempotencyPersistenceMapper;
import it.aruba.receiptservice.mapper.IdempotencyRecordMapper;
import it.aruba.receiptservice.repository.IdempotencyRecordRepository;
import it.aruba.receiptservice.repository.ReceiptRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IdempotencyWriter {
  private final IdempotencyRecordRepository repository;
  private final IdempotencyPersistenceMapper persistenceMapper;
  private final IdempotencyRecordMapper mapper;
  private final ReceiptRepository receiptRepository;

  public IdempotencyRecordDTO save(IdempotencyRecordDTO dto, UUID receiptId, OperationType operationType) {
    var receipt = receiptRepository.getReferenceById(receiptId);
    return mapper.convertToDTO(repository.saveAndFlush(persistenceMapper.toEntity(dto, receipt, operationType)));
  }
}
