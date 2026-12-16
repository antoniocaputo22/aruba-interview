package it.aruba.receiptservice.validator;

import it.aruba.receiptservice.dto.OrganizationAbilitationDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.entity.ReceiptType;
import it.aruba.receiptservice.exception.ConflictValueException;
import it.aruba.receiptservice.exception.EligibilityException;
import it.aruba.receiptservice.exception.ReceiptNotFoundException;
import java.util.UUID;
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

  public static void validateReceiptIsNotCancellation(ReceiptDTO original) {
    if (ReceiptType.CANCELLATION.equals(original.getReceiptType())) {
      throw new ConflictValueException(
          original.getId(), "A cancellation document cannot be cancelled.");
    }
  }

  public static void validateReceiptExists(boolean receiptExists, UUID receiptToCancelId) {
    if (!receiptExists) {
      throw new ReceiptNotFoundException(receiptToCancelId);
    }
  }
}
