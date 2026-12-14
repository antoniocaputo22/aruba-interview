package it.aruba.accountservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.aruba.accountservice.entity.OrganizationStatus;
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
public class OrganizationDTO {
  private UUID id;
  private String identifier;
  private String legalName;
  private OrganizationStatus status;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;
}
