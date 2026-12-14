package it.aruba.accountservice.reader;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.mapper.OrganizationMapper;
import it.aruba.accountservice.repository.OrganizationRepository;
import it.aruba.accountservice.repository.specification.OrganizationSpecification;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationReader {

  private final OrganizationRepository organizationRepository;
  private final OrganizationMapper organizationMapper;

  public Optional<OrganizationDTO> getOrganizationByIdentifier(String identifier) {
    Optional<Organization> organizationOptional =
        organizationRepository.findByIdentifier(identifier);
    return organizationOptional.map(organizationMapper::convertToDTO);
  }

  public Optional<OrganizationDTO> getOrganizationByLegalName(String legalName) {
    Optional<Organization> organizationOptional =
        organizationRepository.findByLegalName(legalName);
    return organizationOptional.map(organizationMapper::convertToDTO);
  }

  public Optional<OrganizationDTO> getOrganizationById(UUID id) {
    Optional<Organization> organizationOptional = organizationRepository.findById(id);
    return organizationOptional.map(organizationMapper::convertToDTO);
  }

  public void lockOrganization(UUID id) {
    organizationRepository.findByIdForUpdate(id);
  }

  public Page<OrganizationDTO> listOrganizations(
      Integer page, Integer size, OrganizationDTO filter) {
    Pageable pageable = Pageable.ofSize(size).withPage(page);
    return organizationRepository
        .findAll(
            OrganizationSpecification.withFilters(filter.getStatus(), filter.getIdentifier()),
            pageable)
        .map(organizationMapper::convertToDTO);
  }
}
