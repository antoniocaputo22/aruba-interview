package it.aruba.accountservice.writer;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.mapper.OrganizationMapper;
import it.aruba.accountservice.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrganizationWriter {

  private final OrganizationRepository organizationRepository;
  private final OrganizationMapper organizationMapper;

  public OrganizationDTO saveOrganization(OrganizationDTO organization) {
    Organization organizationEntity = organizationMapper.convertToEntity(organization);
    Organization createdOrganization = organizationRepository.save(organizationEntity);
    return organizationMapper.convertToDTO(createdOrganization);
  }

  public void updateOrganizationStatus(OrganizationDTO organization) {
    Organization organizationEntity = organizationMapper.convertToEntity(organization);
    organizationRepository.updateStatusById(
        organizationEntity.getId(), organizationEntity.getStatus());
  }
}
