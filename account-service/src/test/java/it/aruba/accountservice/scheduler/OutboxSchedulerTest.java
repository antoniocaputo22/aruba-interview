package it.aruba.accountservice.scheduler;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.producer.AccountEventProducer;
import it.aruba.accountservice.service.OutboxEventService;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.SendResult;

@ExtendWith(MockitoExtension.class)
class OutboxSchedulerTest {

  @Mock private OutboxEventService outboxEventService;
  @Mock private AccountEventProducer accountEventProducer;

  @InjectMocks private OutboxScheduler scheduler;

  @AfterEach
  void clearInterruptedStatus() {
    Thread.interrupted();
  }

  @Test
  void publishPendingEventsMarksEventPublishedAfterBrokerAcknowledgement() {
    OutboxEventDTO event = event();
    when(outboxEventService.getPendingEvents()).thenReturn(List.of(event));
    when(accountEventProducer.publish(event.getAggregateId(), event.getPayload()))
        .thenReturn(CompletableFuture.completedFuture(null));

    scheduler.publishPendingEvents();

    verify(outboxEventService).markAsPublished(event);
    verify(outboxEventService, never()).markAsFailed(event, "error");
  }

  @Test
  void publishPendingEventsMarksEventFailedWhenBrokerSendFails() {
    OutboxEventDTO event = event();
    when(outboxEventService.getPendingEvents()).thenReturn(List.of(event));
    when(accountEventProducer.publish(event.getAggregateId(), event.getPayload()))
        .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker unavailable")));

    scheduler.publishPendingEvents();

    org.mockito.ArgumentCaptor<String> errorCaptor =
        org.mockito.ArgumentCaptor.forClass(String.class);
    verify(outboxEventService).markAsFailed(org.mockito.ArgumentMatchers.eq(event), errorCaptor.capture());
    assertTrue(errorCaptor.getValue().contains("broker unavailable"));
    verify(outboxEventService, never()).markAsPublished(event);
  }

  @Test
  void publishPendingEventsRestoresInterruptAndDoesNotMarkInterruptedEventFailed() throws Exception {
    OutboxEventDTO event = event();
    CompletableFuture<SendResult<String, String>> pendingSend = new CompletableFuture<>();
    when(outboxEventService.getPendingEvents()).thenReturn(List.of(event));
    when(accountEventProducer.publish(event.getAggregateId(), event.getPayload()))
        .thenReturn(pendingSend);
    Thread.currentThread().interrupt();

    scheduler.publishPendingEvents();

    assertTrue(Thread.currentThread().isInterrupted());
    verify(outboxEventService, never()).markAsPublished(event);
    verify(outboxEventService, never())
        .markAsFailed(org.mockito.ArgumentMatchers.eq(event), org.mockito.ArgumentMatchers.anyString());
  }

  @Test
  void publishPendingEventsDoesNothingWhenThereAreNoPendingEvents() {
    when(outboxEventService.getPendingEvents()).thenReturn(List.of());

    scheduler.publishPendingEvents();

    verify(accountEventProducer, never()).publish(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyString());
  }

  private OutboxEventDTO event() {
    return OutboxEventDTO.builder()
        .id(UUID.randomUUID())
        .aggregateId(UUID.randomUUID())
        .payload("{\"status\":\"ACTIVE\"}")
        .build();
  }
}
