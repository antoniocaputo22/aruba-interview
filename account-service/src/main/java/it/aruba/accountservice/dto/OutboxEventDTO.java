package it.aruba.accountservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.aruba.accountservice.entity.AggregateType;
import it.aruba.accountservice.entity.EventType;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@Builder
@ToString
@JsonIgnoreProperties(ignoreUnknown = true)
public class OutboxEventDTO {
  private UUID id;
  private UUID aggregateId;
  private AggregateType aggregateType;
  private Long aggregateVersion;
  private EventType eventType;
  private String payload;
  private LocalDateTime occurredAt;
  private LocalDateTime publishedAt;
  private Integer attempts;
  private LocalDateTime nextAttemptAt;
  private String lastError;
}
