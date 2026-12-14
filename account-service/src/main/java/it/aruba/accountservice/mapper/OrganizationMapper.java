package it.aruba.accountservice.mapper;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.model.*;
import java.util.UUID;
import org.mapstruct.*;
import org.springframework.data.domain.Page;

@Mapper(componentModel = "spring")
public interface OrganizationMapper {

  OrganizationDTO convertToDTO(Organization organization);

  @Mapping(target = "organizationProducts", ignore = true)
  Organization convertToEntity(OrganizationDTO organizationDTO);

  @Mapping(target = "updatedAt", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "status", constant = "ACTIVE")
  @Mapping(target = "id", ignore = true)
  OrganizationDTO convertToDTO(CreateOrganizationRequest createOrganizationRequest);

  CreateOrganizationResponse convertToResponse(OrganizationDTO organizationDTO);

  OrganizationResponse convertToOrganizationResponse(OrganizationDTO organizationDTO);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "identifier", source = "identifier")
  @Mapping(target = "status", source = "status")
  OrganizationDTO convertToFilter(String identifier, OrganizationStatus status);

  @Mapping(target = "totalPages", source = "totalPages")
  @Mapping(target = "totalElements", source = "totalElements")
  @Mapping(target = "size", source = "size")
  @Mapping(target = "page", source = "number")
  @Mapping(target = "items", source = "content")
  OrganizationCollectionResponse convertToCollectionResponse(Page<OrganizationDTO> organizations);

  OrganizationListItem convertToOrganizationListItem(OrganizationDTO organizationDTO);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "uuid")
  @Mapping(target = "status", source = "updateOrganizationStatusRequest.status")
  OrganizationDTO convertToDTO(
      UUID uuid, UpdateOrganizationStatusRequest updateOrganizationStatusRequest);

  UpdateOrganizationStatusResponse convertToUpdateOrganizationStatusResponse(
      OrganizationDTO organizationDTO);
}
