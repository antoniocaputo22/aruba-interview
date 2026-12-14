package it.aruba.accountservice.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.entity.AggregateType;
import it.aruba.accountservice.entity.EventType;
import it.aruba.accountservice.entity.OutboxEvent;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class OutboxEventMapperTest {

  private final OutboxEventMapper outboxEventMapper = Mappers.getMapper(OutboxEventMapper.class);

  @Test
  void convertCreatedOrganizationToDTOSetsOrganizationCreatedMetadata() {
    UUID aggregateId = UUID.randomUUID();

    OutboxEventDTO event =
        outboxEventMapper.convertCreatedOrganizationToDTO(
            aggregateId, "{\"name\":\"Org\"}", 5L);

    assertEquals(aggregateId, event.getAggregateId());
    assertEquals(AggregateType.ORGANIZATION, event.getAggregateType());
    assertEquals(EventType.ORGANIZATION_CREATED, event.getEventType());
    assertEquals("{\"name\":\"Org\"}", event.getPayload());
    assertEquals(5L, event.getAggregateVersion());
    assertEquals(0, event.getAttempts());
    assertNotNull(event.getOccurredAt());
    assertNotNull(event.getNextAttemptAt());
  }

  @Test
  void convertUpdatedOrganizationToDTOUsesProvidedEventType() {
    UUID aggregateId = UUID.randomUUID();

    OutboxEventDTO event =
        outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            aggregateId, "{\"status\":\"SUSPENDED\"}", EventType.ORGANIZATION_SUSPENDED, 3L);

    assertEquals(aggregateId, event.getAggregateId());
    assertEquals(AggregateType.ORGANIZATION, event.getAggregateType());
    assertEquals(EventType.ORGANIZATION_SUSPENDED, event.getEventType());
    assertEquals("{\"status\":\"SUSPENDED\"}", event.getPayload());
    assertEquals(3L, event.getAggregateVersion());
    assertEquals(0, event.getAttempts());
    assertNotNull(event.getOccurredAt());
    assertNotNull(event.getNextAttemptAt());
  }

  @Test
  void convertToEntityCopiesDTOFields() {
    OutboxEventDTO event =
        OutboxEventDTO.builder()
            .id(UUID.randomUUID())
            .aggregateId(UUID.randomUUID())
            .aggregateType(AggregateType.ORGANIZATION)
            .aggregateVersion(7L)
            .eventType(EventType.ORGANIZATION_CREATED)
            .payload("{\"name\":\"Org\"}")
            .attempts(0)
            .build();

    OutboxEvent entity = outboxEventMapper.convertToEntity(event);

    assertEquals(event.getId(), entity.getId());
    assertEquals(event.getAggregateId(), entity.getAggregateId());
    assertEquals(event.getAggregateType(), entity.getAggregateType());
    assertEquals(event.getAggregateVersion(), entity.getAggregateVersion());
    assertEquals(event.getEventType(), entity.getEventType());
    assertEquals(event.getPayload(), entity.getPayload());
    assertEquals(event.getAttempts(), entity.getAttempts());
  }
}
