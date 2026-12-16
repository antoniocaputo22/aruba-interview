package it.aruba.receiptservice.mapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import it.aruba.receiptservice.dto.OutboxEventDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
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

  @Mapping(target = "aggregateId", source = "id")
  @Mapping(target = "aggregateType", constant = "RECEIPT")
  @Mapping(target = "aggregateVersion", constant = "1L")
  @Mapping(target = "eventType", expression = "java(EventType.RECEIPT_ISSUED.name())")
  @Mapping(target = "payload", expression = "java(objectMapper.valueToTree(receipt))")
  @Mapping(target = "occurredAt", expression = "java(LocalDateTime.now())")
  @Mapping(target = "attempts", constant = "0")
  OutboxEventDTO convertToDTO(ReceiptDTO receipt, @Context ObjectMapper objectMapper);

  @Mapping(target = "aggregateId", source = "id")
  @Mapping(target = "aggregateType", constant = "RECEIPT")
  @Mapping(target = "aggregateVersion", constant = "1L")
  @Mapping(target = "eventType", expression = "java(EventType.RECEIPT_CANCELLED.name())")
  @Mapping(target = "payload", expression = "java(objectMapper.valueToTree(receipt))")
  @Mapping(target = "occurredAt", expression = "java(LocalDateTime.now())")
  @Mapping(target = "attempts", constant = "0")
  OutboxEventDTO convertCancelledToDTO(ReceiptDTO receipt, @Context ObjectMapper objectMapper);
}
