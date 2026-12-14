package it.aruba.accountservice.writer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.entity.OutboxEvent;
import it.aruba.accountservice.mapper.OutboxEventMapper;
import it.aruba.accountservice.repository.OutboxEventRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OutboxEventWriterTest {

  @Mock private OutboxEventRepository outboxEventRepository;
  @Mock private OutboxEventMapper outboxEventMapper;

  @InjectMocks private OutboxEventWriter outboxEventWriter;

  @Test
  void saveMapsDTOAndPersistsEvent() {
    UUID aggregateId = UUID.randomUUID();
    OutboxEventDTO event =
        OutboxEventDTO.builder().aggregateId(aggregateId).aggregateVersion(5L).build();
    OutboxEvent entity = new OutboxEvent();
    when(outboxEventMapper.convertToEntity(event)).thenReturn(entity);

    outboxEventWriter.save(event);

    assertEquals(5L, event.getAggregateVersion());
    verify(outboxEventMapper).convertToEntity(event);
    verify(outboxEventRepository).save(entity);
  }

  @Test
  void markPublishedDelegatesEventIdToRepository() {
    UUID id = UUID.randomUUID();

    outboxEventWriter.markPublished(OutboxEventDTO.builder().id(id).build());

    verify(outboxEventRepository).markPublishedById(id);
  }

  @Test
  void markFailedIncrementsAttemptsAndSchedulesExponentialBackoff() {
    UUID id = UUID.randomUUID();
    OutboxEventDTO event = OutboxEventDTO.builder().id(id).attempts(1).build();
    LocalDateTime before = LocalDateTime.now();

    outboxEventWriter.markFailed(event, "broker unavailable");

    LocalDateTime after = LocalDateTime.now();
    org.mockito.ArgumentCaptor<LocalDateTime> nextAttemptCaptor =
        org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
    verify(outboxEventRepository)
        .markFailedById(eq(id), eq(2), eq("broker unavailable"), nextAttemptCaptor.capture());
    assertThat(nextAttemptCaptor.getValue())
        .isBetween(before.plusSeconds(10), after.plusSeconds(10));
  }

  @Test
  void firstFailureUsesFiveSecondsAndBoundsBackoffAtFiveMinutes() {
    UUID id = UUID.randomUUID();
    OutboxEventDTO firstFailure = OutboxEventDTO.builder().id(id).attempts(0).build();
    LocalDateTime before = LocalDateTime.now();
    outboxEventWriter.markFailed(firstFailure, "failure");
    LocalDateTime after = LocalDateTime.now();
    org.mockito.ArgumentCaptor<LocalDateTime> firstNextAttempt =
        org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
    verify(outboxEventRepository)
        .markFailedById(eq(id), eq(1), eq("failure"), firstNextAttempt.capture());
    assertThat(firstNextAttempt.getValue()).isBetween(before.plusSeconds(5), after.plusSeconds(5));

    OutboxEventDTO manyFailures = OutboxEventDTO.builder().id(id).attempts(20).build();
    before = LocalDateTime.now();
    outboxEventWriter.markFailed(manyFailures, "failure");
    after = LocalDateTime.now();
    org.mockito.ArgumentCaptor<LocalDateTime> cappedNextAttempt =
        org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
    verify(outboxEventRepository)
        .markFailedById(eq(id), eq(21), eq("failure"), cappedNextAttempt.capture());
    assertThat(cappedNextAttempt.getValue()).isBetween(before.plusSeconds(300), after.plusSeconds(300));
  }

  @Test
  void markFailedTruncatesLongErrorMessages() {
    UUID id = UUID.randomUUID();
    outboxEventWriter.markFailed(
        OutboxEventDTO.builder().id(id).attempts(0).build(), "x".repeat(5000));
    verify(outboxEventRepository)
        .markFailedById(eq(id), eq(1), eq("x".repeat(1000)), org.mockito.ArgumentMatchers.any());
  }
}
