package it.aruba.accountservice.mapper;

import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.model.EnableProductRequest;
import it.aruba.accountservice.model.EnableProductResponse;
import it.aruba.accountservice.model.OrganizationProductResponse;
import it.aruba.accountservice.model.OrganizationProductStatus;
import java.util.UUID;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(
    componentModel = "spring",
    uses = {OrganizationMapper.class, ProductMapper.class})
public interface OrganizationProductMapper {

  @Mapping(target = "organizationId", source = "organization.id")
  @Mapping(target = "productId", source = "product.id")
  @Mapping(target = "organizationStatus", source = "organization.status")
  it.aruba.accountservice.model.OrganizationProductEligibilityResponse convertToEligibilityResponse(
      OrganizationProductDTO dto);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organization", source = "organization")
  @Mapping(target = "product", source = "product")
  @Mapping(target = "enabled", source = "enabled")
  @Mapping(target = "eligible", source = "eligible")
  OrganizationProductDTO convertToEligibilityDTO(
      OrganizationDTO organization, ProductDTO product, boolean enabled, boolean eligible);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organization.id", source = "organizationId")
  @Mapping(target = "product.id", source = "productId")
  @Mapping(target = "startDate", source = "enableProductRequest.startDate")
  @Mapping(target = "endDate", source = "enableProductRequest.endDate")
  OrganizationProductDTO convertToDTO(
      UUID organizationId, UUID productId, EnableProductRequest enableProductRequest);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organization.id", source = "organizationId")
  @Mapping(target = "product.id", source = "productId")
  OrganizationProductDTO convertToDTO(UUID organizationId, UUID productId);

  @Mapping(target = "productName", source = "product.name")
  @Mapping(target = "productId", source = "product.id")
  @Mapping(target = "organizationId", source = "organization.id")
  @Mapping(
      target = "status",
      expression = "java(it.aruba.accountservice.model.EnableProductResponse.StatusEnum.ENABLED)")
  EnableProductResponse convertToResponse(OrganizationProductDTO organizationProductEnabled);

  @Mapping(target = "productName", source = "product.name")
  @Mapping(target = "productId", source = "product.id")
  @Mapping(target = "organizationId", source = "organization.id")
  OrganizationProductResponse convertToOrganizationProductResponse(
      OrganizationProductDTO organizationProduct);

  @Mapping(target = "sendEvent", ignore = true)
  @Mapping(target = "enabled", ignore = true)
  @Mapping(target = "eligible", ignore = true)
  OrganizationProductDTO convertToDTO(OrganizationProduct organizationProduct);

  @Mapping(target = "sendEvent", constant = "true")
  @Mapping(target = "enabled", ignore = true)
  @Mapping(target = "eligible", ignore = true)
  OrganizationProductDTO convertToCreatedDTO(OrganizationProduct organizationProduct);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "startDate", source = "startDate")
  @Mapping(target = "endDate", source = "endDate")
  @Mapping(
      target = "status",
      expression = "java(it.aruba.accountservice.entity.ProductStatus.ENABLED)")
  @Mapping(target = "sendEvent", constant = "true")
  void updateOrganizationProduct(
      @MappingTarget OrganizationProductDTO organizationProduct,
      OrganizationProductDTO organizationProductToEnable);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organization.id", source = "organization.id")
  @Mapping(target = "product.id", source = "product.id")
  @Mapping(target = "startDate", source = "startDate")
  @Mapping(target = "endDate", source = "endDate")
  @Mapping(
      target = "status",
      expression = "java(it.aruba.accountservice.entity.ProductStatus.ENABLED)")
  OrganizationProduct convertToEntity(OrganizationProductDTO organizationProductToCreate);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organization.id", source = "organizationId")
  @Mapping(target = "status", source = "status")
  OrganizationProductDTO convertToDTO(UUID organizationId, OrganizationProductStatus status);
}
