package it.aruba.receiptservice.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.aruba.receiptservice.dto.OutboxEventDTO;
import it.aruba.receiptservice.dto.ReceiptEventPayloadDTO;
import it.aruba.receiptservice.entity.EventType;
import it.aruba.receiptservice.entity.OutboxEvent;
import java.time.LocalDateTime;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(
    componentModel = "spring",
    imports = {EventType.class, LocalDateTime.class})
public interface OutboxEventMapper {

  @Mapping(target = "publishedAt", ignore = true)
  @Mapping(target = "nextAttemptAt", ignore = true)
  @Mapping(target = "lastError", ignore = true)
  @Mapping(target = "id", ignore = true)
  OutboxEvent convertToEntity(OutboxEventDTO dto);

  @Mapping(target = "aggregateId", source = "payload.id")
  @Mapping(target = "aggregateType", constant = "RECEIPT")
  @Mapping(target = "aggregateVersion", constant = "1L")
  @Mapping(target = "eventType", expression = "java(EventType.RECEIPT_ISSUED.name())")
  @Mapping(target = "payload", expression = "java(objectMapper.valueToTree(payload))")
  @Mapping(target = "occurredAt", expression = "java(LocalDateTime.now())")
  @Mapping(target = "attempts", constant = "0")
  OutboxEventDTO convertToDTO(
      ReceiptEventPayloadDTO payload, @Context ObjectMapper objectMapper);

  @Mapping(target = "aggregateId", source = "payload.id")
  @Mapping(target = "aggregateType", constant = "RECEIPT")
  @Mapping(target = "aggregateVersion", constant = "1L")
  @Mapping(target = "eventType", expression = "java(EventType.RECEIPT_CANCELLED.name())")
  @Mapping(target = "payload", expression = "java(objectMapper.valueToTree(payload))")
  @Mapping(target = "occurredAt", expression = "java(LocalDateTime.now())")
  @Mapping(target = "attempts", constant = "0")
  OutboxEventDTO convertCancelledToDTO(
      ReceiptEventPayloadDTO payload, @Context ObjectMapper objectMapper);
}
