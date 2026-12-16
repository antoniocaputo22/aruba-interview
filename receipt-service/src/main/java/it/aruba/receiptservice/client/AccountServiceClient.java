package it.aruba.receiptservice.client;

import it.aruba.receiptservice.client.api.OrganizationProductsApi;
import it.aruba.receiptservice.client.model.OrganizationProductEligibilityResponse;
import it.aruba.receiptservice.dto.OrganizationAbilitationDTO;
import it.aruba.receiptservice.exception.ExternalServiceException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccountServiceClient {

  private final OrganizationProductsApi organizationProductsApi;

  public OrganizationAbilitationDTO checkOrganizationProductEligibility(
      UUID organizationId, String productName) {
    log.info(
        "Calling checkOrganizationProductEligibility with parameters: organizationId {} - productName {}",
        organizationId,
        productName);
    ResponseEntity<OrganizationProductEligibilityResponse> response =
        organizationProductsApi.checkOrganizationProductEligibilityWithHttpInfo(
            organizationId, productName);
    log.info(
        "Response from checkOrganizationProductEligibility: Status {} - Payload: {}",
        response.getStatusCode(),
        response.getBody());
    OrganizationProductEligibilityResponse organizationProductEligibility = response.getBody();
    if (organizationProductEligibility == null) {
      throw new ExternalServiceException("checkOrganizationProductEligibility", "Payload is null");
    }
    return new OrganizationAbilitationDTO(
        organizationId,
        organizationProductEligibility.getEnabled(),
        organizationProductEligibility.getEligible());
  }
}
