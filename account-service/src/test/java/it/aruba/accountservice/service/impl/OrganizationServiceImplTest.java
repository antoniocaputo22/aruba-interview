package it.aruba.accountservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.reader.OrganizationReader;
import it.aruba.accountservice.service.OutboxEventService;
import it.aruba.accountservice.writer.OrganizationWriter;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrganizationServiceImplTest {

  @Mock private OrganizationReader organizationReader;
  @Mock private OrganizationWriter organizationWriter;
  @Mock private OutboxEventService outboxEventService;

  @InjectMocks private OrganizationServiceImpl organizationService;

  @Test
  void createOrganizationSavesAndPublishesCreatedOrganization() {
    OrganizationDTO request =
        OrganizationDTO.builder().identifier("ORG-123").legalName("Example Org").build();
    OrganizationDTO created =
        OrganizationDTO.builder().id(UUID.randomUUID()).identifier("ORG-123").build();
    when(organizationReader.getOrganizationByIdentifier("ORG-123")).thenReturn(Optional.empty());
    when(organizationWriter.saveOrganization(request)).thenReturn(created);

    OrganizationDTO result = organizationService.createOrganization(request);

    assertSame(created, result);
    InOrder inOrder = inOrder(organizationReader, organizationWriter, outboxEventService);
    inOrder.verify(organizationReader).getOrganizationByIdentifier("ORG-123");
    inOrder.verify(organizationWriter).saveOrganization(request);
    inOrder.verify(outboxEventService).saveOrganizationCreated(created);
  }

  @Test
  void createOrganizationAllowsDuplicateLegalNames() {
    OrganizationDTO request =
        OrganizationDTO.builder().identifier("ORG-456").legalName("Duplicate Org").build();
    when(organizationReader.getOrganizationByIdentifier("ORG-456"))
        .thenReturn(Optional.empty());
    OrganizationDTO created = OrganizationDTO.builder().id(UUID.randomUUID()).build();
    when(organizationWriter.saveOrganization(request)).thenReturn(created);
    assertSame(created, organizationService.createOrganization(request));
  }

  @Test
  void createOrganizationRejectsExistingOrganizationWithoutWritingOrPublishing() {
    UUID existingId = UUID.randomUUID();
    OrganizationDTO request =
        OrganizationDTO.builder().identifier("ORG-123").legalName("Duplicate Org").build();
    OrganizationDTO existing =
        OrganizationDTO.builder().id(existingId).identifier("ORG-123").build();
    when(organizationReader.getOrganizationByIdentifier("ORG-123"))
        .thenReturn(Optional.of(existing));

    EntityAlreadyExistException exception =
        assertThrows(
            EntityAlreadyExistException.class,
            () -> organizationService.createOrganization(request));

    assertEquals(EntitiesException.ORGANIZATION, exception.getEntity());
    assertEquals(existingId, exception.getEntityId());
    verifyNoInteractions(organizationWriter, outboxEventService);
  }

  @Test
  void getOrganizationReturnsOrganizationById() {
    UUID organizationId = UUID.randomUUID();
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).identifier("ORG-123").build();
    when(organizationReader.getOrganizationById(organizationId)).thenReturn(Optional.of(organization));

    OrganizationDTO result = organizationService.getOrganizationById(organizationId);

    assertSame(organization, result);
  }

  @Test
  void getOrganizationRejectsUnknownId() {
    UUID organizationId = UUID.randomUUID();
    when(organizationReader.getOrganizationById(organizationId)).thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> organizationService.getOrganizationById(organizationId));

    assertEquals(EntitiesException.ORGANIZATION, exception.getEntity());
    assertEquals(organizationId, exception.getRequestId());
  }

  @Test
  void updateOrganizationStatusPublishesChange() {
    UUID organizationId = UUID.randomUUID();
    OrganizationDTO current =
        OrganizationDTO.builder()
            .id(organizationId)
            .identifier("ORG-123")
            .status(it.aruba.accountservice.entity.OrganizationStatus.ACTIVE)
            .build();
    OrganizationDTO update =
        OrganizationDTO.builder()
            .id(organizationId)
            .status(it.aruba.accountservice.entity.OrganizationStatus.SUSPENDED)
            .build();
    when(organizationReader.getOrganizationById(organizationId)).thenReturn(Optional.of(current));

    OrganizationDTO result = organizationService.updateOrganizationStatus(update);

    assertEquals(it.aruba.accountservice.entity.OrganizationStatus.SUSPENDED, result.getStatus());
    InOrder inOrder = inOrder(organizationReader, organizationWriter, outboxEventService);
    inOrder.verify(organizationReader).getOrganizationById(organizationId);
    inOrder.verify(organizationWriter).updateOrganizationStatus(current);
    inOrder.verify(outboxEventService).saveOrganizationStatusUpdated(current);
  }

  @Test
  void updateOrganizationStatusIsIdempotentForCurrentStatus() {
    UUID organizationId = UUID.randomUUID();
    OrganizationDTO current =
        OrganizationDTO.builder()
            .id(organizationId)
            .status(it.aruba.accountservice.entity.OrganizationStatus.ACTIVE)
            .build();
    OrganizationDTO update =
        OrganizationDTO.builder()
            .id(organizationId)
            .status(it.aruba.accountservice.entity.OrganizationStatus.ACTIVE)
            .build();
    when(organizationReader.getOrganizationById(organizationId)).thenReturn(Optional.of(current));

    OrganizationDTO result = organizationService.updateOrganizationStatus(update);

    assertSame(current, result);
    verifyNoInteractions(organizationWriter, outboxEventService);
  }
}
