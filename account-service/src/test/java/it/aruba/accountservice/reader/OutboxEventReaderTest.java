package it.aruba.accountservice.reader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.entity.AggregateType;
import it.aruba.accountservice.entity.OutboxEvent;
import it.aruba.accountservice.mapper.OutboxEventMapper;
import it.aruba.accountservice.repository.OutboxEventRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class OutboxEventReaderTest {

  @Mock private OutboxEventRepository outboxEventRepository;
  @Mock private OutboxEventMapper outboxEventMapper;

  @InjectMocks private OutboxEventReader outboxEventReader;

  @Test
  void findLastAggregateVersionDelegatesToRepository() {
    UUID aggregateId = UUID.randomUUID();
    when(outboxEventRepository.findLastAggregateVersion(
            aggregateId, AggregateType.ORGANIZATION))
        .thenReturn(4);

    int version =
        outboxEventReader.findLastAggregateVersion(aggregateId, AggregateType.ORGANIZATION);

    assertEquals(4, version);
    verify(outboxEventRepository)
        .findLastAggregateVersion(aggregateId, AggregateType.ORGANIZATION);
  }

  @Test
  void getPendingEventsLimitsAttemptsAndMapsResults() {
    List<OutboxEvent> entities = List.of(new OutboxEvent());
    List<OutboxEventDTO> events = List.of(OutboxEventDTO.builder().id(UUID.randomUUID()).build());
    ReflectionTestUtils.setField(outboxEventReader, "maxAttempts", 3);
    ReflectionTestUtils.setField(outboxEventReader, "batchSize", 50);
    when(outboxEventRepository.findPendingEvents(3, PageRequest.of(0, 50))).thenReturn(entities);
    when(outboxEventMapper.convertToDTO(entities)).thenReturn(events);

    assertSame(events, outboxEventReader.getPendingEvents());

    verify(outboxEventRepository).findPendingEvents(3, PageRequest.of(0, 50));
    verify(outboxEventMapper).convertToDTO(entities);
  }
}
