package it.aruba.accountservice.service;

import it.aruba.accountservice.dto.OrganizationProductDTO;
import java.util.UUID;
import java.util.List;

public interface OrganizationProductService {

  OrganizationProductDTO enableOrganizationProduct(
      OrganizationProductDTO organizationProductToEnable);

  List<OrganizationProductDTO> listOrganizationProducts(OrganizationProductDTO filter);

  void disableOrganizationProduct(OrganizationProductDTO organizationProductToDelete);

  OrganizationProductDTO checkEligibility(UUID organizationId, String productName);
}
