package it.aruba.accountservice.service;

import it.aruba.accountservice.dto.OrganizationDTO;
import java.util.UUID;
import org.springframework.data.domain.Page;

public interface OrganizationService {

  OrganizationDTO createOrganization(OrganizationDTO createOrganizationDTO);

  OrganizationDTO getOrganizationById(UUID id);

  Page<OrganizationDTO> listOrganizations(Integer page, Integer size, OrganizationDTO filter);

  OrganizationDTO updateOrganizationStatus(OrganizationDTO organization);
}
