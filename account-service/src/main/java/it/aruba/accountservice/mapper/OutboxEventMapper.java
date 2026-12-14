package it.aruba.accountservice.mapper;

import it.aruba.accountservice.dto.OutboxEventDTO;
import it.aruba.accountservice.entity.EventType;
import it.aruba.accountservice.entity.OutboxEvent;
import java.util.List;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface OutboxEventMapper {

  @Mapping(target = "aggregateId", source = "aggregateId")
  @Mapping(target = "aggregateVersion", source = "aggregateVersion")
  @Mapping(target = "payload", source = "payload")
  @Mapping(
      target = "eventType",
      expression = "java(it.aruba.accountservice.entity.EventType.ORGANIZATION_CREATED)")
  @Mapping(
      target = "aggregateType",
      expression = "java(it.aruba.accountservice.entity.AggregateType.ORGANIZATION)")
  @Mapping(target = "attempts", expression = "java(0)")
  @Mapping(target = "occurredAt", expression = "java(java.time.LocalDateTime.now())")
  @Mapping(target = "nextAttemptAt", expression = "java(java.time.LocalDateTime.now())")
  OutboxEventDTO convertCreatedOrganizationToDTO(
      UUID aggregateId, String payload, Long aggregateVersion);

  @Mapping(target = "aggregateId", source = "aggregateId")
  @Mapping(target = "aggregateVersion", source = "aggregateVersion")
  @Mapping(target = "payload", source = "payload")
  @Mapping(target = "eventType", source = "eventType")
  @Mapping(
      target = "aggregateType",
      expression = "java(it.aruba.accountservice.entity.AggregateType.ORGANIZATION)")
  @Mapping(target = "attempts", expression = "java(0)")
  @Mapping(target = "occurredAt", expression = "java(java.time.LocalDateTime.now())")
  @Mapping(target = "nextAttemptAt", expression = "java(java.time.LocalDateTime.now())")
  OutboxEventDTO convertUpdatedStatusOrganizationToDTO(
      UUID aggregateId, String payload, EventType eventType, Long aggregateVersion);

  OutboxEvent convertToEntity(OutboxEventDTO event);

  OutboxEventDTO convertToDTO(OutboxEvent outboxEvent);

  List<OutboxEventDTO> convertToDTO(List<OutboxEvent> outboxEvents);
}
