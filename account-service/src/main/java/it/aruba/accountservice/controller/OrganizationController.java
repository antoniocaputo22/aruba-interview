package it.aruba.accountservice.controller;

import it.aruba.accountservice.api.OrganizationsApi;
import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.mapper.OrganizationMapper;
import it.aruba.accountservice.model.*;
import it.aruba.accountservice.service.OrganizationService;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
public class OrganizationController implements OrganizationsApi {

  private final OrganizationMapper organizationMapper;
  private final OrganizationService organizationService;

  @Override
  public ResponseEntity<CreateOrganizationResponse> createOrganization(
      CreateOrganizationRequest createOrganizationRequest) {
    OrganizationDTO organization = organizationMapper.convertToDTO(createOrganizationRequest);
    OrganizationDTO createdOrganization = organizationService.createOrganization(organization);
    CreateOrganizationResponse response = organizationMapper.convertToResponse(createdOrganization);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.getId())
            .toUri();
    return ResponseEntity.created(location).body(response);
  }

  @Override
  public ResponseEntity<OrganizationResponse> getOrganization(UUID id) {
    OrganizationDTO organization = organizationService.getOrganizationById(id);
    OrganizationResponse response = organizationMapper.convertToOrganizationResponse(organization);
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<OrganizationCollectionResponse> listOrganizations(
      Integer page, Integer size, OrganizationStatus status, String identifier) {
    OrganizationDTO filter = organizationMapper.convertToFilter(identifier, status);
    Page<OrganizationDTO> organizations = organizationService.listOrganizations(page, size, filter);
    OrganizationCollectionResponse response =
        organizationMapper.convertToCollectionResponse(organizations);
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<UpdateOrganizationStatusResponse> updateOrganizationStatus(
      UUID id, UpdateOrganizationStatusRequest updateOrganizationStatusRequest) {
    OrganizationDTO organizationUpdate =
        organizationMapper.convertToDTO(id, updateOrganizationStatusRequest);
    OrganizationDTO updatedOrganization =
        organizationService.updateOrganizationStatus(organizationUpdate);
    UpdateOrganizationStatusResponse response =
        organizationMapper.convertToUpdateOrganizationStatusResponse(updatedOrganization);
    return ResponseEntity.ok(response);
  }
}
