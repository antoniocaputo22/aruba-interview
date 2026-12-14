package it.aruba.accountservice.reader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationStatus;
import it.aruba.accountservice.mapper.OrganizationMapper;
import it.aruba.accountservice.repository.OrganizationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class OrganizationReaderTest {

  @Mock private OrganizationRepository organizationRepository;
  @Mock private OrganizationMapper organizationMapper;

  @InjectMocks private OrganizationReader organizationReader;

  @Test
  void getOrganizationByIdentifierMapsPresentEntity() {
    Organization entity = new Organization();
    OrganizationDTO dto = OrganizationDTO.builder().identifier("ORG-1").build();
    when(organizationRepository.findByIdentifier("ORG-1")).thenReturn(Optional.of(entity));
    when(organizationMapper.convertToDTO(entity)).thenReturn(dto);

    assertSame(dto, organizationReader.getOrganizationByIdentifier("ORG-1").orElseThrow());
  }

  @Test
  void getOrganizationByLegalNameReturnsEmptyWhenMissing() {
    when(organizationRepository.findByLegalName("Missing")).thenReturn(Optional.empty());

    assertEquals(Optional.empty(), organizationReader.getOrganizationByLegalName("Missing"));
  }

  @Test
  void getOrganizationByIdMapsEntity() {
    UUID id = UUID.randomUUID();
    Organization entity = new Organization();
    OrganizationDTO dto = OrganizationDTO.builder().id(id).build();
    when(organizationRepository.findById(id)).thenReturn(Optional.of(entity));
    when(organizationMapper.convertToDTO(entity)).thenReturn(dto);

    assertSame(dto, organizationReader.getOrganizationById(id).orElseThrow());
  }

  @Test
  void listOrganizationsAppliesFiltersAndMapsPage() {
    Organization entity = new Organization();
    OrganizationDTO filter =
        OrganizationDTO.builder()
            .identifier("ORG-1")
            .status(OrganizationStatus.ACTIVE)
            .build();
    OrganizationDTO mapped = OrganizationDTO.builder().id(UUID.randomUUID()).build();
    Page<Organization> entities = new PageImpl<>(List.of(entity));
    when(organizationRepository.findAll(any(Specification.class), eq(PageRequest.of(2, 5))))
        .thenReturn(entities);
    when(organizationMapper.convertToDTO(entity)).thenReturn(mapped);

    Page<OrganizationDTO> result = organizationReader.listOrganizations(2, 5, filter);

    assertEquals(List.of(mapped), result.getContent());
    verify(organizationRepository).findAll(any(Specification.class), eq(PageRequest.of(2, 5)));
  }
}
