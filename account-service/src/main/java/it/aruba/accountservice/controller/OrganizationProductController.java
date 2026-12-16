package it.aruba.accountservice.controller;

import it.aruba.accountservice.api.OrganizationProductsApi;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.mapper.OrganizationProductMapper;
import it.aruba.accountservice.model.*;
import it.aruba.accountservice.service.OrganizationProductService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class OrganizationProductController implements OrganizationProductsApi {

  private final OrganizationProductMapper organizationProductMapper;
  private final OrganizationProductService organizationProductService;

  @Override
  public ResponseEntity<Void> disableOrganizationProduct(UUID organizationId, UUID productId) {
    OrganizationProductDTO organizationProductToDelete =
        organizationProductMapper.convertToDTO(organizationId, productId);
    organizationProductService.disableOrganizationProduct(organizationProductToDelete);
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<EnableProductResponse> enableOrganizationProduct(
      UUID organizationId, UUID productId, EnableProductRequest enableProductRequest) {
    OrganizationProductDTO organizationProductToEnable =
        organizationProductMapper.convertToDTO(organizationId, productId, enableProductRequest);
    OrganizationProductDTO organizationProductEnabled =
        organizationProductService.enableOrganizationProduct(organizationProductToEnable);
    EnableProductResponse response =
        organizationProductMapper.convertToResponse(organizationProductEnabled);
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<OrganizationProductCollectionResponse> listOrganizationProducts(
      UUID organizationId, OrganizationProductStatus status) {
    OrganizationProductDTO filter = organizationProductMapper.convertToDTO(organizationId, status);
    List<OrganizationProductDTO> organizationProducts =
        organizationProductService.listOrganizationProducts(filter);
    List<OrganizationProductResponse> responses =
        organizationProducts.stream()
            .map(organizationProductMapper::convertToOrganizationProductResponse)
            .toList();
    return ResponseEntity.ok(new OrganizationProductCollectionResponse().items(responses));
  }

  @Override
  public ResponseEntity<OrganizationProductEligibilityResponse> checkOrganizationProductEligibility(
      UUID organizationId, String productName) {
    OrganizationProductDTO organizationProduct =
        organizationProductService.checkEligibility(organizationId, productName);
    OrganizationProductEligibilityResponse response =
        organizationProductMapper.convertToEligibilityResponse(organizationProduct);
    return ResponseEntity.ok(response);
  }
}
