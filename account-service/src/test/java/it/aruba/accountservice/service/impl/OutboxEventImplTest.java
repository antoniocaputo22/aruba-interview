package it.aruba.accountservice.service.impl;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.entity.AggregateType;
import it.aruba.accountservice.entity.EventType;
import it.aruba.accountservice.entity.OrganizationStatus;
import it.aruba.accountservice.mapper.OutboxEventMapper;
import it.aruba.accountservice.reader.OutboxEventReader;
import it.aruba.accountservice.reader.OrganizationReader;
import it.aruba.accountservice.writer.OutboxEventWriter;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OutboxEventImplTest {

  @Mock private OutboxEventReader outboxEventReader;
  @Mock private OutboxEventWriter outboxEventWriter;
  @Mock private OutboxEventMapper outboxEventMapper;
  @Mock private ObjectMapper objectMapper;
  @Mock private OrganizationReader organizationReader;

  @InjectMocks private OutboxEventImpl outboxEventService;

  @Test
  void saveOrganizationCreatedDelegatesEventDTOToWriter() throws Exception {
    UUID organizationId = UUID.randomUUID();
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).identifier("ORG-123").build();
    OutboxEventDTO event =
        OutboxEventDTO.builder()
            .aggregateId(organizationId)
            .aggregateType(AggregateType.ORGANIZATION)
            .build();
    when(outboxEventReader.findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION))
        .thenReturn(4);
    when(objectMapper.writeValueAsString(organization)).thenReturn("{\"identifier\":\"ORG-123\"}");
    when(outboxEventMapper.convertCreatedOrganizationToDTO(
            organizationId, "{\"identifier\":\"ORG-123\"}", 5L))
        .thenReturn(event);

    outboxEventService.saveOrganizationCreated(organization);

    verify(objectMapper).writeValueAsString(organization);
    verify(outboxEventMapper)
        .convertCreatedOrganizationToDTO(organizationId, "{\"identifier\":\"ORG-123\"}", 5L);
    InOrder inOrder = Mockito.inOrder(outboxEventReader, outboxEventWriter);
    inOrder.verify(outboxEventReader)
        .findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION);
    inOrder.verify(outboxEventWriter).save(event);
  }

  @Test
  void saveOrganizationStatusUpdatedUsesReactivatedEventForActiveStatus() throws Exception {
    UUID organizationId = UUID.randomUUID();
    OrganizationDTO organization =
        OrganizationDTO.builder()
            .id(organizationId)
            .status(OrganizationStatus.ACTIVE)
            .build();
    OutboxEventDTO event =
        OutboxEventDTO.builder()
            .aggregateId(organizationId)
            .aggregateType(AggregateType.ORGANIZATION)
            .build();
    when(outboxEventReader.findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION))
        .thenReturn(2);
    when(objectMapper.writeValueAsString(organization)).thenReturn("{\"status\":\"ACTIVE\"}");
    when(outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            organizationId,
            "{\"status\":\"ACTIVE\"}",
            EventType.ORGANIZATION_REACTIVATED,
            3L))
        .thenReturn(event);

    outboxEventService.saveOrganizationStatusUpdated(organization);

    verify(outboxEventMapper)
        .convertUpdatedStatusOrganizationToDTO(
            organizationId,
            "{\"status\":\"ACTIVE\"}",
            EventType.ORGANIZATION_REACTIVATED,
            3L);
    InOrder inOrder = Mockito.inOrder(outboxEventReader, outboxEventWriter);
    inOrder.verify(outboxEventReader)
        .findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION);
    inOrder.verify(outboxEventWriter).save(event);
  }

  @Test
  void saveOrganizationStatusUpdatedUsesSuspendedEventForSuspendedStatus() throws Exception {
    UUID organizationId = UUID.randomUUID();
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).status(OrganizationStatus.SUSPENDED).build();
    OutboxEventDTO event = OutboxEventDTO.builder().aggregateId(organizationId).build();
    when(outboxEventReader.findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION))
        .thenReturn(1);
    when(objectMapper.writeValueAsString(organization)).thenReturn("{\"status\":\"SUSPENDED\"}");
    when(outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            organizationId,
            "{\"status\":\"SUSPENDED\"}",
            EventType.ORGANIZATION_SUSPENDED,
            2L))
        .thenReturn(event);

    outboxEventService.saveOrganizationStatusUpdated(organization);

    verify(outboxEventMapper)
        .convertUpdatedStatusOrganizationToDTO(
            organizationId,
            "{\"status\":\"SUSPENDED\"}",
            EventType.ORGANIZATION_SUSPENDED,
            2L);
    verify(outboxEventWriter).save(event);
  }

  @Test
  void saveOrganizationProductEnabledDelegatesEnabledEventDTOToWriter() throws Exception {
    UUID organizationId = UUID.randomUUID();
    OrganizationProductDTO organizationProduct =
        OrganizationProductDTO.builder()
            .organization(OrganizationDTO.builder().id(organizationId).build())
            .build();
    OutboxEventDTO event =
        OutboxEventDTO.builder()
            .aggregateId(organizationId)
            .aggregateType(AggregateType.ORGANIZATION)
            .build();
    when(outboxEventReader.findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION))
        .thenReturn(0);
    when(objectMapper.writeValueAsString(organizationProduct)).thenReturn("{\"enabled\":true}");
    when(outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            organizationId, "{\"enabled\":true}", EventType.PRODUCT_ENABLED, 1L))
        .thenReturn(event);

    outboxEventService.saveOrganizationProductEnabled(organizationProduct);

    verify(outboxEventMapper)
        .convertUpdatedStatusOrganizationToDTO(
            organizationId, "{\"enabled\":true}", EventType.PRODUCT_ENABLED, 1L);
    InOrder inOrder = Mockito.inOrder(outboxEventReader, outboxEventWriter);
    inOrder.verify(outboxEventReader)
        .findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION);
    inOrder.verify(outboxEventWriter).save(event);
  }

  @Test
  void saveOrganizationProductDisabledDelegatesDisabledEventDTOToWriter() throws Exception {
    UUID organizationId = UUID.randomUUID();
    OrganizationProductDTO organizationProduct =
        OrganizationProductDTO.builder()
            .organization(OrganizationDTO.builder().id(organizationId).build())
            .build();
    OutboxEventDTO event =
        OutboxEventDTO.builder()
            .aggregateId(organizationId)
            .aggregateType(AggregateType.ORGANIZATION)
            .build();
    when(outboxEventReader.findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION))
        .thenReturn(0);
    when(objectMapper.writeValueAsString(organizationProduct)).thenReturn("{\"enabled\":false}");
    when(outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            organizationId, "{\"enabled\":false}", EventType.PRODUCT_DISABLED, 1L))
        .thenReturn(event);

    outboxEventService.saveOrganizationProductDisabled(organizationProduct);

    verify(outboxEventMapper)
        .convertUpdatedStatusOrganizationToDTO(
            organizationId, "{\"enabled\":false}", EventType.PRODUCT_DISABLED, 1L);
    InOrder inOrder = Mockito.inOrder(outboxEventReader, outboxEventWriter);
    inOrder.verify(outboxEventReader)
        .findLastAggregateVersion(organizationId, AggregateType.ORGANIZATION);
    inOrder.verify(outboxEventWriter).save(event);
  }

  @Test
  void getPendingEventsReturnsReaderResults() {
    List<OutboxEventDTO> events = List.of(OutboxEventDTO.builder().id(UUID.randomUUID()).build());
    when(outboxEventReader.getPendingEvents()).thenReturn(events);

    assertSame(events, outboxEventService.getPendingEvents());
  }

  @Test
  void markAsPublishedDelegatesToWriter() {
    OutboxEventDTO event = OutboxEventDTO.builder().id(UUID.randomUUID()).build();

    outboxEventService.markAsPublished(event);

    verify(outboxEventWriter).markPublished(event);
  }

  @Test
  void markAsFailedDelegatesErrorToWriter() {
    OutboxEventDTO event = OutboxEventDTO.builder().id(UUID.randomUUID()).build();

    outboxEventService.markAsFailed(event, "broker unavailable");

    verify(outboxEventWriter).markFailed(event, "broker unavailable");
  }
}
