package it.aruba.accountservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import it.aruba.accountservice.entity.ProductStatus;
import java.util.UUID;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductDTO {
  private UUID id;
  private String name;
  private String description;
  private ProductStatus status;
}
