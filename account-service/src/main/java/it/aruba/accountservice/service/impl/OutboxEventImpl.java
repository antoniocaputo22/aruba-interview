package it.aruba.accountservice.service.impl;

import static it.aruba.accountservice.entity.EventType.PRODUCT_DISABLED;
import static it.aruba.accountservice.entity.EventType.PRODUCT_ENABLED;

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
import it.aruba.accountservice.service.OutboxEventService;
import it.aruba.accountservice.writer.OutboxEventWriter;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxEventImpl implements OutboxEventService {

  private final OutboxEventReader outboxEventReader;
  private final OutboxEventWriter outboxEventWriter;
  private final OutboxEventMapper outboxEventMapper;
  private final ObjectMapper objectMapper;
  private final OrganizationReader organizationReader;

  @Override
  @SneakyThrows
  public void saveOrganizationCreated(OrganizationDTO organization) {
    log.info("Saving organization created event for organization: {}", organization);
    Long aggregateVersion = getAggregateVersion(organization.getId());
    String payload = objectMapper.writeValueAsString(organization);
    OutboxEventDTO outboxEvent =
        outboxEventMapper.convertCreatedOrganizationToDTO(
            organization.getId(), payload, aggregateVersion);
    outboxEventWriter.save(outboxEvent);
    log.info("Organization created event saved successfully on outbox: {}", outboxEvent);
  }

  @Override
  @SneakyThrows
  public void saveOrganizationStatusUpdated(OrganizationDTO organization) {
    log.info("Saving organization status updated event for organization: {}", organization);
    Long aggregateVersion = getAggregateVersion(organization.getId());
    String payload = objectMapper.writeValueAsString(organization);
    EventType eventType =
        OrganizationStatus.ACTIVE.equals(organization.getStatus())
            ? EventType.ORGANIZATION_REACTIVATED
            : EventType.ORGANIZATION_SUSPENDED;
    OutboxEventDTO outboxEvent =
        outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            organization.getId(), payload, eventType, aggregateVersion);
    outboxEventWriter.save(outboxEvent);
    log.info("Organization status updated event saved successfully on outbox: {}", outboxEvent);
  }

  @Override
  @SneakyThrows
  public void saveOrganizationProductEnabled(OrganizationProductDTO organizationProduct) {
    log.info(
        "Saving organization product enabled event for organizationProduct: {}",
        organizationProduct);
    Long aggregateVersion = getAggregateVersion(organizationProduct.getOrganization().getId());
    String payload = objectMapper.writeValueAsString(organizationProduct);
    OutboxEventDTO outboxEvent =
        outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            organizationProduct.getOrganization().getId(),
            payload,
            PRODUCT_ENABLED,
            aggregateVersion);
    outboxEventWriter.save(outboxEvent);
    log.info("Organization product enabled event saved successfully on outbox: {}", outboxEvent);
  }

  @Override
  @SneakyThrows
  public void saveOrganizationProductDisabled(OrganizationProductDTO organizationProduct) {
    log.info(
        "Saving organization product disabled event for organizationProduct: {}",
        organizationProduct);
    Long aggregateVersion = getAggregateVersion(organizationProduct.getOrganization().getId());
    String payload = objectMapper.writeValueAsString(organizationProduct);
    OutboxEventDTO outboxEvent =
        outboxEventMapper.convertUpdatedStatusOrganizationToDTO(
            organizationProduct.getOrganization().getId(),
            payload,
            PRODUCT_DISABLED,
            aggregateVersion);
    outboxEventWriter.save(outboxEvent);
    log.info("Organization product disabled event saved successfully on outbox: {}", outboxEvent);
  }

  private Long getAggregateVersion(UUID aggregateId) {
    organizationReader.lockOrganization(aggregateId);
    int actualAggregateVersion =
        outboxEventReader.findLastAggregateVersion(aggregateId, AggregateType.ORGANIZATION);
    return (long) actualAggregateVersion + 1;
  }

  @Override
  public List<OutboxEventDTO> getPendingEvents() {
    List<OutboxEventDTO> pendingEvents = outboxEventReader.getPendingEvents();
    log.info("Retrieved {} events: {}", pendingEvents.size(), pendingEvents);
    return pendingEvents;
  }

  @Override
  public void markAsPublished(OutboxEventDTO event) {
    outboxEventWriter.markPublished(event);
    log.info("Outbox event {} marked as Published successfully", event.getId());
  }

  @Override
  public void markAsFailed(OutboxEventDTO event, String errorMessage) {
    outboxEventWriter.markFailed(event, errorMessage);
    log.info("Outbox event {} marked as Failed successfully", event.getId());
  }
}
