package it.aruba.accountservice.service.impl;

import static it.aruba.accountservice.validator.OrganizationValidator.validateExistingOrganization;
import static it.aruba.accountservice.validator.OrganizationValidator.validateOrganizationExists;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.reader.OrganizationReader;
import it.aruba.accountservice.service.OrganizationService;
import it.aruba.accountservice.service.OutboxEventService;
import it.aruba.accountservice.writer.OrganizationWriter;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {

  private final OrganizationReader organizationReader;
  private final OrganizationWriter organizationWriter;
  private final OutboxEventService outboxEventService;

  @Override
  @Transactional
  public OrganizationDTO createOrganization(OrganizationDTO createOrganizationDTO) {
    Optional<OrganizationDTO> existingOrganization =
        organizationReader.getOrganizationByIdentifier(createOrganizationDTO.getIdentifier());
    validateExistingOrganization(existingOrganization);
    OrganizationDTO createdOrganization =
        organizationWriter.saveOrganization(createOrganizationDTO);
    log.info(
        "Organization with identifier {} created successfully.",
        createOrganizationDTO.getIdentifier());
    outboxEventService.saveOrganizationCreated(createdOrganization);
    return createdOrganization;
  }

  @Override
  public OrganizationDTO getOrganizationById(UUID id) {
    Optional<OrganizationDTO> organization = organizationReader.getOrganizationById(id);
    validateOrganizationExists(organization.isEmpty(), id);
    log.info("Organization with id {} retrieved successfully.", id);
    return organization.get();
  }

  @Override
  public Page<OrganizationDTO> listOrganizations(
      Integer page, Integer size, OrganizationDTO filter) {
    Page<OrganizationDTO> organizations = organizationReader.listOrganizations(page, size, filter);
    log.info(
        "Organizations retrieved successfully. Page: {}, Size: {}, Total Elements: {}",
        organizations.getNumber(),
        organizations.getSize(),
        organizations.getTotalElements());
    return organizations;
  }

  @Override
  @Transactional
  public OrganizationDTO updateOrganizationStatus(OrganizationDTO organizationToUpdate) {
    OrganizationDTO organization = getOrganizationById(organizationToUpdate.getId());
    if (organization.getStatus().equals(organizationToUpdate.getStatus())) {
      log.info(
          "Organization with id {} already has status {}. No update needed.",
          organization.getId(),
          organization.getStatus());
      return organization;
    }
    updateOrganizationStatus(organizationToUpdate, organization);
    outboxEventService.saveOrganizationStatusUpdated(organization);
    return organization;
  }

  private void updateOrganizationStatus(
      OrganizationDTO organizationToUpdate, OrganizationDTO organization) {
    organization.setStatus(organizationToUpdate.getStatus());
    organizationWriter.updateOrganizationStatus(organization);
    log.info(
        "Organization with id {} status updated to {} successfully.",
        organization.getId(),
        organization.getStatus());
  }
}
