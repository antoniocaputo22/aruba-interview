package it.aruba.accountservice.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationStatus;
import it.aruba.accountservice.model.CreateOrganizationRequest;
import it.aruba.accountservice.model.UpdateOrganizationStatusRequest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import java.util.List;

class OrganizationMapperTest {

  private final OrganizationMapper mapper = Mappers.getMapper(OrganizationMapper.class);

  @Test
  void convertsOrganizationEntityToDto() {
    UUID id = UUID.randomUUID();
    Organization entity = new Organization();
    entity.setId(id);
    entity.setIdentifier("ORG-1");
    entity.setLegalName("Example Org");
    entity.setStatus(OrganizationStatus.SUSPENDED);

    OrganizationDTO dto = mapper.convertToDTO(entity);

    assertEquals(id, dto.getId());
    assertEquals("ORG-1", dto.getIdentifier());
    assertEquals("Example Org", dto.getLegalName());
    assertEquals(OrganizationStatus.SUSPENDED, dto.getStatus());
  }

  @Test
  void convertsCreateRequestToActiveOrganizationWithoutIdentity() {
    OrganizationDTO dto =
        mapper.convertToDTO(new CreateOrganizationRequest("ORG-2", "New Org"));

    assertNull(dto.getId());
    assertEquals("ORG-2", dto.getIdentifier());
    assertEquals("New Org", dto.getLegalName());
    assertEquals(OrganizationStatus.ACTIVE, dto.getStatus());
  }

  @Test
  void convertsStatusUpdateAndPagedResults() {
    UUID id = UUID.randomUUID();
    OrganizationDTO update =
        mapper.convertToDTO(
            id, new UpdateOrganizationStatusRequest(it.aruba.accountservice.model.OrganizationStatus.SUSPENDED));
    assertEquals(id, update.getId());
    assertEquals(OrganizationStatus.SUSPENDED, update.getStatus());

    OrganizationDTO item = OrganizationDTO.builder().identifier("ORG-3").build();
    var response =
        mapper.convertToCollectionResponse(
            new PageImpl<>(List.of(item), PageRequest.of(0, 10), 1));
    assertEquals(1, response.getItems().size());
    assertEquals("ORG-3", response.getItems().get(0).getIdentifier());
    assertEquals(1, response.getTotalElements());
    assertEquals(0, response.getPage());
  }
}
