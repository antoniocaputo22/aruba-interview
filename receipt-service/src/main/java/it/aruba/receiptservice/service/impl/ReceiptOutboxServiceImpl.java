package it.aruba.receiptservice.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.aruba.receiptservice.dto.OutboxEventDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.mapper.OutboxEventMapper;
import it.aruba.receiptservice.mapper.ReceiptEventPayloadMapper;
import it.aruba.receiptservice.service.ReceiptOutboxService;
import it.aruba.receiptservice.writer.OutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReceiptOutboxServiceImpl implements ReceiptOutboxService {
  private final ObjectMapper objectMapper;
  private final OutboxEventMapper outboxEventMapper;
  private final ReceiptEventPayloadMapper receiptEventPayloadMapper;
  private final OutboxWriter outboxWriter;

  @Override
  public void createIssuedEvent(ReceiptDTO receipt) {
    OutboxEventDTO event =
        outboxEventMapper.convertToDTO(
            receiptEventPayloadMapper.toEventPayload(receipt), objectMapper);
    outboxWriter.save(event);
  }

  @Override
  public void createCancelledEvent(ReceiptDTO receipt) {
    OutboxEventDTO event =
        outboxEventMapper.convertCancelledToDTO(
            receiptEventPayloadMapper.toEventPayload(receipt), objectMapper);
    outboxWriter.save(event);
  }
}
