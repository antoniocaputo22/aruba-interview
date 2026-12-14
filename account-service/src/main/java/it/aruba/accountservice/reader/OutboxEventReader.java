package it.aruba.accountservice.reader;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.entity.AggregateType;
import it.aruba.accountservice.entity.OutboxEvent;
import it.aruba.accountservice.mapper.OutboxEventMapper;
import it.aruba.accountservice.repository.OutboxEventRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class OutboxEventReader {

  private final OutboxEventRepository outboxEventRepository;
  private final OutboxEventMapper outboxEventMapper;

  @Value("${configuration.outbox.maxAttempts:5}")
  private Integer maxAttempts;

  @Value("${configuration.outbox.batchSize:50}")
  private Integer batchSize;

  public int findLastAggregateVersion(UUID aggregateId, AggregateType aggregateType) {
    return outboxEventRepository.findLastAggregateVersion(aggregateId, aggregateType);
  }

  @Transactional(readOnly = true)
  public List<OutboxEventDTO> getPendingEvents() {
    List<OutboxEvent> pendingOutboxEvents =
        outboxEventRepository.findPendingEvents(maxAttempts, PageRequest.of(0, batchSize));
    return outboxEventMapper.convertToDTO(pendingOutboxEvents);
  }
}
