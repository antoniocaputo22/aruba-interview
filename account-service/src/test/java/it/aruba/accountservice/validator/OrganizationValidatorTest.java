package it.aruba.accountservice.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OrganizationValidatorTest {

  @Test
  void validateExistingOrganizationAcceptsEmptyResult() {
    assertDoesNotThrow(() -> OrganizationValidator.validateExistingOrganization(Optional.empty()));
  }

  @Test
  void validateExistingOrganizationRejectsExistingOrganization() {
    UUID id = UUID.randomUUID();

    EntityAlreadyExistException exception =
        assertThrows(
            EntityAlreadyExistException.class,
            () ->
                OrganizationValidator.validateExistingOrganization(
                    Optional.of(OrganizationDTO.builder().id(id).build())));

    assertEquals(EntitiesException.ORGANIZATION, exception.getEntity());
    assertEquals(id, exception.getEntityId());
  }

  @Test
  void validateOrganizationExistsOnlyRejectsMissingEntity() {
    UUID id = UUID.randomUUID();

    assertDoesNotThrow(() -> OrganizationValidator.validateOrganizationExists(false, id));
    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> OrganizationValidator.validateOrganizationExists(true, id));
    assertEquals(EntitiesException.ORGANIZATION, exception.getEntity());
    assertEquals(id, exception.getRequestId());
  }
}
