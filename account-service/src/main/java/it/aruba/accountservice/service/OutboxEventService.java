package it.aruba.accountservice.service;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.OutboxEventDTO;
import java.util.List;

public interface OutboxEventService {
  void saveOrganizationCreated(OrganizationDTO organization);

  void saveOrganizationStatusUpdated(OrganizationDTO organization);

  void saveOrganizationProductEnabled(OrganizationProductDTO organizationProduct);

  void saveOrganizationProductDisabled(OrganizationProductDTO organizationProduct);

  List<OutboxEventDTO> getPendingEvents();

  void markAsPublished(OutboxEventDTO event);

  void markAsFailed(OutboxEventDTO event, String errorMessage);
}
