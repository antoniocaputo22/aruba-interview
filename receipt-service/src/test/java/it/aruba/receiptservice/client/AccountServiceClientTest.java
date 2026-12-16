package it.aruba.receiptservice.client;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import it.aruba.receiptservice.client.api.OrganizationProductsApi;
import it.aruba.receiptservice.client.model.OrganizationProductEligibilityResponse;
import it.aruba.receiptservice.exception.ExternalServiceException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class AccountServiceClientTest {
  @Mock OrganizationProductsApi api;
  @InjectMocks AccountServiceClient client;

  @Test
  void mapsSuccessfulEligibilityResponse() {
    UUID organizationId = UUID.randomUUID();
    OrganizationProductEligibilityResponse payload = new OrganizationProductEligibilityResponse();
    payload.setEnabled(true);
    payload.setEligible(true);
    when(api.checkOrganizationProductEligibilityWithHttpInfo(organizationId, "SCONTRINA"))
        .thenReturn(new ResponseEntity<>(payload, HttpStatus.OK));
    var result = client.checkOrganizationProductEligibility(organizationId, "SCONTRINA");
    assertEquals(organizationId, result.organizationId());
    assertTrue(result.enabled());
    assertTrue(result.eligibility());
  }

  @Test
  void rejectsMalformedNullPayload() {
    when(api.checkOrganizationProductEligibilityWithHttpInfo(any(), any()))
        .thenReturn(new ResponseEntity<>(null, HttpStatus.OK));
    assertThrows(ExternalServiceException.class,
        () -> client.checkOrganizationProductEligibility(UUID.randomUUID(), "SCONTRINA"));
  }
}
