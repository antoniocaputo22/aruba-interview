package it.aruba.receiptservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.aruba.receiptservice.entity.OperationType;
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
public class IdempotencyRecordDTO {
  private UUID id;
  private UUID organizationId;
  private OperationType operationType;
  private String idempotencyKey;
  private String requestHash;
}
