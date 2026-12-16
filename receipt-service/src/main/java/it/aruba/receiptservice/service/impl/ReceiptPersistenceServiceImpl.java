package it.aruba.receiptservice.service.impl;

import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptNumberCounterDTO;
import it.aruba.receiptservice.entity.OperationType;
import it.aruba.receiptservice.entity.ReceiptType;
import it.aruba.receiptservice.reader.ReceiptNumberCounterReader;
import it.aruba.receiptservice.service.ReceiptOutboxService;
import it.aruba.receiptservice.service.ReceiptPersistenceService;
import it.aruba.receiptservice.writer.IdempotencyWriter;
import it.aruba.receiptservice.writer.ReceiptLineWriter;
import it.aruba.receiptservice.writer.ReceiptNumberCounterWriter;
import it.aruba.receiptservice.writer.ReceiptWriter;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ReceiptPersistenceServiceImpl implements ReceiptPersistenceService {
  private final ReceiptNumberCounterReader counterReader;
  private final ReceiptNumberCounterWriter counterWriter;
  private final ReceiptWriter receiptWriter;
  private final ReceiptLineWriter lineWriter;
  private final IdempotencyWriter idempotencyWriter;
  private final ReceiptOutboxService outboxService;

  @Transactional
  @Override
  public ReceiptDTO persist(ReceiptDTO request) {
    Long number = nextReceiptNumber(request.getOrganizationId(), request.getCashRegisterId());
    ReceiptDTO saved = receiptWriter.save(request, number);
    saved.setLines(lineWriter.saveAll(request.getLines(), saved.getId()));
    IdempotencyRecordDTO idempotency =
        idempotencyWriter.save(
            request.getCreationIdempotencyRecord(), saved.getId(), OperationType.CREATE_RECEIPT);
    saved.setCreationIdempotencyRecord(idempotency);
    outboxService.createIssuedEvent(saved);
    return saved;
  }

  @Transactional
  @Override
  public ReceiptDTO persistCancellation(ReceiptDTO request) {
    Long number = nextReceiptNumber(request.getOrganizationId(), request.getCashRegisterId());
    request.setReceiptType(ReceiptType.CANCELLATION);
    ReceiptDTO saved = receiptWriter.save(request, number);
    saved.setLines(lineWriter.saveAll(request.getLines(), saved.getId()));
    IdempotencyRecordDTO idempotency =
        idempotencyWriter.save(
            request.getCancellationIdempotencyRecord(),
            saved.getId(),
            OperationType.CANCEL_RECEIPT);
    saved.setCancellationIdempotencyRecord(idempotency);
    outboxService.createCancelledEvent(saved);
    return saved;
  }

  private Long nextReceiptNumber(UUID organizationId, String cashRegisterId) {
    counterWriter.initializeIfAbsent(organizationId, cashRegisterId);
    ReceiptNumberCounterDTO counter = counterReader.findForUpdate(organizationId, cashRegisterId);
    Long nextNumber = counter.getLastNumber() + 1;
    counterWriter.updateLastNumber(counter.getId(), nextNumber);
    return nextNumber;
  }

  @Transactional
  @Override
  public ReceiptDTO persistCancellationIdempotency(ReceiptDTO cancellation, ReceiptDTO keyRequest) {
    IdempotencyRecordDTO idempotency =
        idempotencyWriter.save(
            keyRequest.getCancellationIdempotencyRecord(),
            cancellation.getId(),
            OperationType.CANCEL_RECEIPT);
    cancellation.setCancellationIdempotencyRecord(idempotency);
    return cancellation;
  }
}
