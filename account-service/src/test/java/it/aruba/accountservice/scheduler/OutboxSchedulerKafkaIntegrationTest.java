package it.aruba.accountservice.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.entity.AggregateType;
import it.aruba.accountservice.entity.EventType;
import it.aruba.accountservice.entity.OutboxEvent;
import it.aruba.accountservice.producer.AccountEventProducer;
import it.aruba.accountservice.repository.OutboxEventRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("junit")
@Transactional
class OutboxSchedulerKafkaIntegrationTest {

  @Autowired private OutboxEventRepository outboxEventRepository;
  @Autowired private OutboxScheduler outboxScheduler;
  @Autowired private EntityManager entityManager;

  @MockitoBean private AccountEventProducer accountEventProducer;
  @MockitoBean private KafkaAdmin kafkaAdmin;

  @Test
  void publishesPendingOutboxEventAndMarksItPublishedAfterAcknowledgement() {
    UUID organizationId = UUID.randomUUID();
    String payload = "{\"identifier\":\"ORG-KAFKA-TEST\"}";
    when(accountEventProducer.publish(organizationId, payload))
        .thenReturn(CompletableFuture.completedFuture(null));

    OutboxEvent event = new OutboxEvent();
    event.setAggregateId(organizationId);
    event.setAggregateType(AggregateType.ORGANIZATION);
    event.setAggregateVersion(1L);
    event.setEventType(EventType.ORGANIZATION_CREATED);
    event.setPayload(payload);
    event.setOccurredAt(LocalDateTime.now());
    event.setAttempts(0);
    event.setNextAttemptAt(LocalDateTime.now().minusSeconds(1));
    OutboxEvent pendingEvent = outboxEventRepository.saveAndFlush(event);

    outboxScheduler.publishPendingEvents();

    verify(accountEventProducer).publish(organizationId, payload);
    entityManager.clear();
    OutboxEvent publishedEvent =
        outboxEventRepository.findById(pendingEvent.getId()).orElseThrow();
    assertThat(publishedEvent.getPublishedAt()).isNotNull();
    assertThat(publishedEvent.getLastError()).isNull();
  }
}
