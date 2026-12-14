package it.aruba.accountservice.validator;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import java.util.Optional;
import java.util.UUID;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = lombok.AccessLevel.PRIVATE)
public class OrganizationValidator {

  public static void validateExistingOrganization(Optional<OrganizationDTO> existingOrganization) {
    if (existingOrganization.isPresent()) {
      OrganizationDTO organization = existingOrganization.get();
      throw new EntityAlreadyExistException(EntitiesException.ORGANIZATION, organization.getId());
    }
  }

  public static void validateOrganizationExists(boolean organizationNotExists, UUID requestedId) {
    if (organizationNotExists) {
      throw new EntityNotFoundException(EntitiesException.ORGANIZATION, requestedId);
    }
  }
}
