package it.aruba.accountservice.validator;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import java.util.Optional;
import java.util.UUID;
import it.aruba.accountservice.exception.ConflictValueException;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ProductValidator {

  private static final String PRODUCT_ASSIGNED_CONFLICT =
      "Product is assigned to one or more organizations.";

  public static void validateExistingProduct(Optional<ProductDTO> optionalProduct) {
    if (optionalProduct.isPresent()) {
      ProductDTO product = optionalProduct.get();
      throw new EntityAlreadyExistException(EntitiesException.PRODUCT, product.getId());
    }
  }

  public static void validateProductExists(boolean productNotExists, UUID requestedId) {
    if (productNotExists) {
      throw new EntityNotFoundException(EntitiesException.PRODUCT, requestedId);
    }
  }

  public static void validateProductNameExists(boolean productNotExists, String requestedName) {
    if (productNotExists) {
      throw new EntityNotFoundException(EntitiesException.PRODUCT, requestedName);
    }
  }

  public static void validateProductNameAvailable(
      Optional<ProductDTO> productWithName, UUID productId) {
    if (productWithName.isPresent() && !productWithName.get().getId().equals(productId)) {
      throw new EntityAlreadyExistException(
          EntitiesException.PRODUCT, productWithName.get().getId());
    }
  }

  public static void validateProductCanBeDeleted(
      Optional<ProductDTO> product, boolean hasOrganizationAssignments, UUID productId) {
    validateProductExists(product.isEmpty(), productId);
    if (hasOrganizationAssignments) {
      throw new ConflictValueException(productId, PRODUCT_ASSIGNED_CONFLICT);
    }
  }
}
