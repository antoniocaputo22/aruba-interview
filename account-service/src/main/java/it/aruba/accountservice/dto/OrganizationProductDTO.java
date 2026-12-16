package it.aruba.accountservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.aruba.accountservice.entity.ProductStatus;
import java.time.LocalDate;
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
public class OrganizationProductDTO {
  private UUID id;
  private OrganizationDTO organization;
  private ProductDTO product;
  private ProductStatus status;
  private LocalDate startDate;
  private LocalDate endDate;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  private boolean sendEvent = false;
  private boolean enabled;
  private boolean eligible;
}
