package it.aruba.accountservice.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductValidatorTest {

  @Test
  void validateExistingProductRejectsExistingProduct() {
    UUID id = UUID.randomUUID();

    EntityAlreadyExistException exception =
        assertThrows(
            EntityAlreadyExistException.class,
            () ->
                ProductValidator.validateExistingProduct(
                    Optional.of(ProductDTO.builder().id(id).build())));

    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    assertEquals(id, exception.getEntityId());
    assertDoesNotThrow(() -> ProductValidator.validateExistingProduct(Optional.empty()));
  }

  @Test
  void validateProductExistsRejectsMissingProduct() {
    UUID id = UUID.randomUUID();

    assertDoesNotThrow(() -> ProductValidator.validateProductExists(false, id));
    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class, () -> ProductValidator.validateProductExists(true, id));
    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    assertEquals(id, exception.getRequestId());
  }

  @Test
  void validateProductNameAvailableAllowsUnclaimedOrSameProductName() {
    UUID id = UUID.randomUUID();

    assertDoesNotThrow(() -> ProductValidator.validateProductNameAvailable(Optional.empty(), id));
    assertDoesNotThrow(
        () ->
            ProductValidator.validateProductNameAvailable(
                Optional.of(ProductDTO.builder().id(id).build()), id));
  }

  @Test
  void validateProductNameAvailableRejectsNameOwnedByAnotherProduct() {
    UUID currentId = UUID.randomUUID();
    UUID ownerId = UUID.randomUUID();

    EntityAlreadyExistException exception =
        assertThrows(
            EntityAlreadyExistException.class,
            () ->
                ProductValidator.validateProductNameAvailable(
                    Optional.of(ProductDTO.builder().id(ownerId).build()), currentId));

    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    assertEquals(ownerId, exception.getEntityId());
  }
}
