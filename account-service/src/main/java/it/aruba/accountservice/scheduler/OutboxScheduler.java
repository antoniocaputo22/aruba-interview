package it.aruba.accountservice.scheduler;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.producer.AccountEventProducer;
import it.aruba.accountservice.service.OutboxEventService;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxScheduler {

  private final OutboxEventService outboxEventService;
  private final AccountEventProducer accountEventProducer;

  @Scheduled(fixedDelayString = "${configuration.outbox.polling-interval:5000}")
  public void publishPendingEvents() {
    List<OutboxEventDTO> events = outboxEventService.getPendingEvents();
    for (OutboxEventDTO event : events) {
      if (!publishEvent(event)) {
        break;
      }
    }
  }

  private boolean publishEvent(OutboxEventDTO event) {
    try {
      accountEventProducer
          .publish(event.getAggregateId(), event.getPayload())
          .get(5, TimeUnit.SECONDS);
      outboxEventService.markAsPublished(event);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      log.error("Publishing event {} interrupted", event.getId(), e);
      return false;
    } catch (Exception e) {
      log.error("Publish event {} failed", event.getId(), e);
      outboxEventService.markAsFailed(event, e.getMessage());
      return true;
    }
  }
}
