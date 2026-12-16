package it.aruba.receiptservice.validator;

import static org.junit.jupiter.api.Assertions.*;

import it.aruba.receiptservice.dto.OrganizationAbilitationDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.entity.ReceiptType;
import it.aruba.receiptservice.exception.ConflictValueException;
import it.aruba.receiptservice.exception.EligibilityException;
import it.aruba.receiptservice.exception.ReceiptNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReceiptValidatorTest {
  @Test
  void rejectsOrganizationNotEnabledOrNotEligible() {
    UUID id = UUID.randomUUID();
    assertThrows(EligibilityException.class,
        () -> ReceiptValidator.validateOrganizationAbilitation(new OrganizationAbilitationDTO(id, false, true)));
    assertThrows(EligibilityException.class,
        () -> ReceiptValidator.validateOrganizationAbilitation(new OrganizationAbilitationDTO(id, true, false)));
    assertDoesNotThrow(
        () -> ReceiptValidator.validateOrganizationAbilitation(new OrganizationAbilitationDTO(id, true, true)));
  }

  @Test
  void requiresExistingOriginalAndRejectsCancellationDocument() {
    UUID id = UUID.randomUUID();
    assertThrows(ReceiptNotFoundException.class, () -> ReceiptValidator.validateReceiptExists(false, id));
    assertDoesNotThrow(() -> ReceiptValidator.validateReceiptExists(true, id));
    assertThrows(ConflictValueException.class,
        () -> ReceiptValidator.validateReceiptIsNotCancellation(
            ReceiptDTO.builder().id(id).receiptType(ReceiptType.CANCELLATION).build()));
    assertDoesNotThrow(() -> ReceiptValidator.validateReceiptIsNotCancellation(
        ReceiptDTO.builder().id(id).receiptType(ReceiptType.SALE).build()));
  }
}
