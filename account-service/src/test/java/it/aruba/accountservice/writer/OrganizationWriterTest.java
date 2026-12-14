package it.aruba.accountservice.writer;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationStatus;
import it.aruba.accountservice.mapper.OrganizationMapper;
import it.aruba.accountservice.repository.OrganizationRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrganizationWriterTest {

  @Mock private OrganizationRepository organizationRepository;
  @Mock private OrganizationMapper organizationMapper;

  @InjectMocks private OrganizationWriter organizationWriter;

  @Test
  void saveOrganizationMapsPersistsAndMapsSavedEntity() {
    OrganizationDTO input = OrganizationDTO.builder().identifier("ORG-1").build();
    Organization entity = new Organization();
    Organization saved = new Organization();
    OrganizationDTO result = OrganizationDTO.builder().id(UUID.randomUUID()).build();
    when(organizationMapper.convertToEntity(input)).thenReturn(entity);
    when(organizationRepository.save(entity)).thenReturn(saved);
    when(organizationMapper.convertToDTO(saved)).thenReturn(result);

    assertSame(result, organizationWriter.saveOrganization(input));

    verify(organizationMapper).convertToEntity(input);
    verify(organizationRepository).save(entity);
    verify(organizationMapper).convertToDTO(saved);
  }

  @Test
  void updateOrganizationStatusMapsIdAndStatusToRepositoryUpdate() {
    UUID id = UUID.randomUUID();
    Organization organization = new Organization();
    organization.setId(id);
    organization.setStatus(OrganizationStatus.SUSPENDED);
    OrganizationDTO dto = OrganizationDTO.builder().id(id).build();
    when(organizationMapper.convertToEntity(dto)).thenReturn(organization);

    organizationWriter.updateOrganizationStatus(dto);

    verify(organizationRepository).updateStatusById(id, OrganizationStatus.SUSPENDED);
  }
}
