package it.aruba.accountservice.reader;

import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.mapper.OrganizationProductMapper;
import it.aruba.accountservice.repository.OrganizationProductRepository;
import it.aruba.accountservice.repository.specification.OrganizationProductSpecification;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationProductReader {

  private final OrganizationProductRepository organizationProductRepository;
  private final OrganizationProductMapper organizationProductMapper;

  public Optional<OrganizationProductDTO> findOrganizationProductByOrganizationIdAndProductId(
      OrganizationProductDTO filter) {
    return organizationProductRepository
        .findByOrganizationIdAndProductId(
            filter.getOrganization().getId(), filter.getProduct().getId())
        .map(organizationProductMapper::convertToDTO);
  }

  public List<OrganizationProductDTO> listOrganizationProducts(OrganizationProductDTO filter) {
    return organizationProductRepository
        .findAll(
            OrganizationProductSpecification.withFilters(
                filter.getOrganization().getId(), filter.getStatus()))
        .stream()
        .map(organizationProductMapper::convertToDTO)
        .toList();
  }

  public OrganizationProductDTO getOrganizationProductById(UUID id) {
    OrganizationProduct organizationProduct =
        organizationProductRepository
            .findById(id)
            .orElseThrow(
                () -> new EntityNotFoundException(EntitiesException.ORGANIZATION_PRODUCT, id));
    return organizationProductMapper.convertToDTO(organizationProduct);
  }

  public boolean hasCurrentlyEnabledAssignment(
      UUID organizationId, String productName, LocalDate today) {
    return organizationProductRepository
            .existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                organizationId, productName, ProductStatus.ENABLED, today, today)
        || organizationProductRepository
            .existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateIsNull(
                organizationId, productName, ProductStatus.ENABLED, today);
  }
}
