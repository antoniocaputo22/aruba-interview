package it.aruba.receiptservice.validator;

import it.aruba.receiptservice.dto.OrganizationAbilitationDTO;
import it.aruba.receiptservice.exception.EligibilityException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ReceiptValidator {

  public static void validateOrganizationAbilitation(
      OrganizationAbilitationDTO organizationAbilitation) {
    if (Boolean.FALSE.equals(organizationAbilitation.eligibility())
        || Boolean.FALSE.equals(organizationAbilitation.enabled())) {
      throw new EligibilityException(
          organizationAbilitation.organizationId(), "Organization not enabled to use SCONTRINA");
    }
  }
}
