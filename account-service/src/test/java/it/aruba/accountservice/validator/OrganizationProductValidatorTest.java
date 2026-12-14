package it.aruba.accountservice.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.exception.ConflictValueException;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.exception.ValidationRequestException;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrganizationProductValidatorTest {

  @Test
  void validateEndDateValueAcceptsFutureOrMissingEndDate() {
    LocalDate start = LocalDate.now();

    assertDoesNotThrow(() -> OrganizationProductValidator.validateEndDateValue(start, null));
    assertDoesNotThrow(
        () -> OrganizationProductValidator.validateEndDateValue(start, start.plusDays(1)));
  }

  @Test
  void validateEndDateValueRejectsEndDateNotAfterStartDate() {
    LocalDate start = LocalDate.now();

    assertThrows(
        ValidationRequestException.class,
        () -> OrganizationProductValidator.validateEndDateValue(start, start));
    assertThrows(
        ValidationRequestException.class,
        () -> OrganizationProductValidator.validateEndDateValue(start, start.minusDays(1)));
  }

  @Test
  void validateOrganizationProductExistsRejectsMissingAssignment() {
    UUID organizationId = UUID.randomUUID();
    OrganizationProductDTO request =
        OrganizationProductDTO.builder()
            .organization(OrganizationDTO.builder().id(organizationId).build())
            .product(ProductDTO.builder().id(UUID.randomUUID()).build())
            .build();

    assertDoesNotThrow(
        () -> OrganizationProductValidator.validateOrganizationProductExists(true, request));
    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> OrganizationProductValidator.validateOrganizationProductExists(false, request));
    assertEquals(EntitiesException.ORGANIZATION_PRODUCT, exception.getEntity());
    assertEquals(organizationId, exception.getRequestId());
  }

  @Test
  void validateEnabledProductWithFutureStartDateOnlyRejectsActiveAssignment() {
    OrganizationProductDTO futureEnabled =
        OrganizationProductDTO.builder()
            .id(UUID.randomUUID())
            .status(ProductStatus.ENABLED)
            .startDate(LocalDate.now().plusDays(1))
            .build();

    assertThrows(
        ConflictValueException.class,
        () -> OrganizationProductValidator.validateEnabledProductWithFutureStartDate(futureEnabled));
    assertDoesNotThrow(
        () ->
            OrganizationProductValidator.validateEnabledProductWithFutureStartDate(
                OrganizationProductDTO.builder()
                    .status(ProductStatus.DISABLED)
                    .startDate(LocalDate.now().plusDays(1))
                    .build()));
    assertDoesNotThrow(
        () ->
            OrganizationProductValidator.validateEnabledProductWithFutureStartDate(
                OrganizationProductDTO.builder()
                    .status(ProductStatus.ENABLED)
                    .startDate(LocalDate.now())
                    .build()));
  }
}
