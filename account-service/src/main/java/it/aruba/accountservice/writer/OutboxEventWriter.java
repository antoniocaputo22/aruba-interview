package it.aruba.accountservice.writer;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.entity.OutboxEvent;
import it.aruba.accountservice.mapper.OutboxEventMapper;
import it.aruba.accountservice.repository.OutboxEventRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class OutboxEventWriter {

  private final OutboxEventRepository outboxEventRepository;
  private final OutboxEventMapper outboxEventMapper;

  @Transactional
  public void save(OutboxEventDTO event) {
    OutboxEvent outboxEvent = outboxEventMapper.convertToEntity(event);
    outboxEventRepository.save(outboxEvent);
  }

  @Transactional
  public void markPublished(OutboxEventDTO event) {
    outboxEventRepository.markPublishedById(event.getId());
  }

  @Transactional
  public void markFailed(OutboxEventDTO event, String errorMessage) {
    int attempts = event.getAttempts() + 1;
    long delay = Math.min(5L * (1L << (attempts - 1)), 300L);
    LocalDateTime nextAttemptAt = LocalDateTime.now().plusSeconds(delay);
    String boundedError = errorMessage == null ? "Unknown publication failure" : errorMessage;
    if (boundedError.length() > 1000) {
      boundedError = boundedError.substring(0, 1000);
    }
    outboxEventRepository.markFailedById(event.getId(), attempts, boundedError, nextAttemptAt);
  }
}
