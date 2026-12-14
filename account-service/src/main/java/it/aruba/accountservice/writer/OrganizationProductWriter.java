package it.aruba.accountservice.writer;

import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.mapper.OrganizationProductMapper;
import it.aruba.accountservice.repository.OrganizationProductRepository;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationProductWriter {

  private final OrganizationProductRepository organizationProductRepository;
  private final OrganizationProductMapper organizationProductMapper;

  public void enableOrganizationProduct(OrganizationProductDTO organizationProduct) {
    organizationProductRepository.updateStatusById(
        organizationProduct.getId(),
        ProductStatus.ENABLED,
        organizationProduct.getStartDate(),
        organizationProduct.getEndDate());
  }

  public OrganizationProductDTO createNewEnabledOrganizationProduct(
      OrganizationProductDTO organizationProductToCreate) {
    OrganizationProduct organizationProduct =
        organizationProductMapper.convertToEntity(organizationProductToCreate);
    OrganizationProduct organizationProductCreated =
        organizationProductRepository.save(organizationProduct);
    return organizationProductMapper.convertToCreatedDTO(organizationProductCreated);
  }

  public void disableOrganizationProduct(OrganizationProductDTO organizationProduct) {
    organizationProductRepository.updateStatusById(
        organizationProduct.getId(), ProductStatus.DISABLED, null, LocalDate.now());
  }
}
