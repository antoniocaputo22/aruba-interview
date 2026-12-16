package it.aruba.receiptservice.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class OutboxEventDTO {
  private UUID aggregateId;
  private String aggregateType;
  private Long aggregateVersion;
  private String eventType;
  private JsonNode payload;
  private LocalDateTime occurredAt;
  private Integer attempts;
}
