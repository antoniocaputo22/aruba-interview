package it.aruba.accountservice.service.impl;

import static it.aruba.accountservice.validator.OrganizationProductValidator.*;
import static it.aruba.accountservice.validator.OrganizationValidator.validateOrganizationExists;
import static it.aruba.accountservice.validator.ProductValidator.validateProductExists;
import static it.aruba.accountservice.validator.ProductValidator.validateProductNameExists;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.OrganizationStatus;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.mapper.OrganizationProductMapper;
import it.aruba.accountservice.reader.OrganizationProductReader;
import it.aruba.accountservice.reader.OrganizationReader;
import it.aruba.accountservice.reader.ProductReader;
import it.aruba.accountservice.service.OrganizationProductService;
import it.aruba.accountservice.service.OutboxEventService;
import it.aruba.accountservice.writer.OrganizationProductWriter;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationProductServiceImpl implements OrganizationProductService {

  private final OrganizationReader organizationReader;
  private final ProductReader productReader;
  private final OrganizationProductReader organizationProductReader;
  private final OrganizationProductWriter organizationProductWriter;
  private final OrganizationProductMapper organizationProductMapper;
  private final OutboxEventService outboxEventService;

  @Override
  @Transactional(readOnly = true)
  public OrganizationProductDTO checkEligibility(UUID organizationId, String productName) {
    Optional<OrganizationDTO> organizationOptional =
        organizationReader.getOrganizationById(organizationId);
    validateOrganizationExists(organizationOptional.isEmpty(), organizationId);
    Optional<ProductDTO> productOptional = productReader.getProductByName(productName);
    validateProductNameExists(productOptional.isEmpty(), productName);
    OrganizationDTO organization = organizationOptional.orElseThrow();
    boolean enabled =
        organizationProductReader.hasCurrentlyEnabledAssignment(
            organizationId, productName, LocalDate.now());
    ProductDTO product = productOptional.orElseThrow();
    boolean eligible = enabled && OrganizationStatus.ACTIVE.equals(organization.getStatus());
    return organizationProductMapper.convertToEligibilityDTO(
        organization, product, enabled, eligible);
  }

  @Override
  @Transactional
  public OrganizationProductDTO enableOrganizationProduct(
      OrganizationProductDTO organizationProductToEnable) {
    validateEndDateValue(
        organizationProductToEnable.getStartDate(), organizationProductToEnable.getEndDate());
    validateOrganizationId(organizationProductToEnable.getOrganization().getId());
    validateProductId(organizationProductToEnable.getProduct().getId());
    Optional<OrganizationProductDTO> optionalOrganizationProduct =
        organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(
            organizationProductToEnable);
    OrganizationProductDTO organizationProduct =
        enableOrganizationProduct(organizationProductToEnable, optionalOrganizationProduct);
    OrganizationProductDTO organizationProductEnabled =
        organizationProductReader.getOrganizationProductById(organizationProduct.getId());
    if (organizationProduct.isSendEvent()) {
      outboxEventService.saveOrganizationProductEnabled(organizationProductEnabled);
    }

    return organizationProductEnabled;
  }

  private OrganizationProductDTO enableOrganizationProduct(
      OrganizationProductDTO organizationProductToEnable,
      Optional<OrganizationProductDTO> optionalOrganizationProduct) {
    return optionalOrganizationProduct
        .map(organizationProductDTO ->
            enableExistingOrganizationProduct(organizationProductToEnable, organizationProductDTO))
        .orElseGet(() -> createOrganizationProduct(organizationProductToEnable));
  }

  private @NonNull OrganizationProductDTO enableExistingOrganizationProduct(
      OrganizationProductDTO organizationProductToEnable,
      OrganizationProductDTO organizationProduct) {
    log.info("Organization Product is already present with id {}", organizationProduct.getId());
    if (isOrganizationProductToUpdate(organizationProductToEnable, organizationProduct)) {
      organizationProductMapper.updateOrganizationProduct(
          organizationProduct, organizationProductToEnable);
      organizationProductWriter.enableOrganizationProduct(organizationProduct);
    }
    return organizationProduct;
  }

  private @NonNull OrganizationProductDTO createOrganizationProduct(
      OrganizationProductDTO organizationProductToEnable) {
    log.info(
        "Organization Product with organizationId {} and productId {} isn't present, proceed with creation",
        organizationProductToEnable.getOrganization().getId(),
        organizationProductToEnable.getProduct().getId());
    OrganizationProductDTO organizationProduct =
        organizationProductWriter.createNewEnabledOrganizationProduct(organizationProductToEnable);
    log.info("Created new organization product with id {}", organizationProduct.getId());
    return organizationProduct;
  }

  @Override
  public List<OrganizationProductDTO> listOrganizationProducts(OrganizationProductDTO filter) {
    validateOrganizationId(filter.getOrganization().getId());
    List<OrganizationProductDTO> organizationProducts =
        organizationProductReader.listOrganizationProducts(filter);
    log.info(
        "Retrieved {} organization with id {} products: {}",
        organizationProducts.size(),
        filter.getOrganization().getId(),
        organizationProducts);
    return organizationProducts;
  }

  @Override
  @Transactional
  public void disableOrganizationProduct(OrganizationProductDTO organizationProductToDelete) {
    validateOrganizationId(organizationProductToDelete.getOrganization().getId());
    validateProductId(organizationProductToDelete.getProduct().getId());
    Optional<OrganizationProductDTO> optionalOrganizationProduct =
        organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(
            organizationProductToDelete);
    if (optionalOrganizationProduct.isEmpty()) {
      return;
    }
    OrganizationProductDTO organizationProduct = optionalOrganizationProduct.get();
    if (ProductStatus.DISABLED.equals(organizationProduct.getStatus())) {
      log.info("Organization product {} already disabled", organizationProduct.getId());
      return;
    }
    validateEnabledProductWithFutureStartDate(organizationProduct);
    organizationProductWriter.disableOrganizationProduct(organizationProduct);
    log.info("Organization Product {} disabled", organizationProduct.getId());
    OrganizationProductDTO organizationProductDisabled =
        organizationProductReader.getOrganizationProductById(organizationProduct.getId());
    outboxEventService.saveOrganizationProductDisabled(organizationProductDisabled);
  }

  private void validateOrganizationId(UUID organizationId) {
    Optional<OrganizationDTO> organization = organizationReader.getOrganizationById(organizationId);
    validateOrganizationExists(organization.isEmpty(), organizationId);
  }

  private void validateProductId(UUID productId) {
    Optional<ProductDTO> product = productReader.getProductById(productId);
    validateProductExists(product.isEmpty(), productId);
  }

  private static boolean isOrganizationProductToUpdate(
      OrganizationProductDTO organizationProductToEnable,
      OrganizationProductDTO organizationProduct) {
    return organizationProduct.getStatus().equals(ProductStatus.DISABLED)
        || !Objects.equals(
            organizationProduct.getStartDate(), organizationProductToEnable.getStartDate())
        || !Objects.equals(
            organizationProduct.getEndDate(), organizationProductToEnable.getEndDate());
  }
}
