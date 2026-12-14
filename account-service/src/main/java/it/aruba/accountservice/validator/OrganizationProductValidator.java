package it.aruba.accountservice.validator;

import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.exception.ConflictValueException;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.exception.ValidationRequestException;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
@Slf4j
public class OrganizationProductValidator {

  public static void validateEndDateValue(LocalDate startDate, LocalDate endDate) {
    if (endDate != null && !endDate.isAfter(startDate)) {
      throw new ValidationRequestException("endDate must be after startDate");
    }
  }

  public static void validateOrganizationProductExists(
      boolean organizationProductExists, OrganizationProductDTO requestsId) {
    if (!organizationProductExists) {
      log.error(
          "Organization {} Product {} not exists",
          requestsId.getOrganization().getId(),
          requestsId.getProduct().getId());
      throw new EntityNotFoundException(
          EntitiesException.ORGANIZATION_PRODUCT, requestsId.getOrganization().getId());
    }
  }

  public static void validateEnabledProductWithFutureStartDate(
      OrganizationProductDTO organizationProduct) {
    if (ProductStatus.ENABLED.equals(organizationProduct.getStatus())
        && organizationProduct.getStartDate().isAfter(LocalDate.now())) {
      throw new ConflictValueException(
          organizationProduct.getId(), "Product disable request made before start date");
    }
  }
}
