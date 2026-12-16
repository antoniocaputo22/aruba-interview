package it.aruba.accountservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.OrganizationStatus;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.exception.ConflictValueException;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.exception.ValidationRequestException;
import it.aruba.accountservice.mapper.OrganizationProductMapper;
import it.aruba.accountservice.reader.OrganizationProductReader;
import it.aruba.accountservice.reader.OrganizationReader;
import it.aruba.accountservice.reader.ProductReader;
import it.aruba.accountservice.service.OutboxEventService;
import it.aruba.accountservice.writer.OrganizationProductWriter;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrganizationProductServiceImplTest {

  @Mock private OrganizationReader organizationReader;
  @Mock private ProductReader productReader;
  @Mock private OrganizationProductReader organizationProductReader;
  @Mock private OrganizationProductWriter organizationProductWriter;
  @Mock private OutboxEventService outboxEventService;

  private final OrganizationProductMapper organizationProductMapper =
      Mappers.getMapper(OrganizationProductMapper.class);
  private OrganizationProductServiceImpl organizationProductService;

  @BeforeEach
  void setUp() {
    organizationProductService =
        new OrganizationProductServiceImpl(
            organizationReader,
            productReader,
            organizationProductReader,
            organizationProductWriter,
            organizationProductMapper,
            outboxEventService);
  }

  @Test
  void checkEligibilityReturnsEligibleForActiveOrganizationWithCurrentAssignment() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    String productName = "Product";
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).status(OrganizationStatus.ACTIVE).build();
    ProductDTO product = ProductDTO.builder().id(productId).name(productName).build();
    when(organizationReader.getOrganizationById(organizationId))
        .thenReturn(Optional.of(organization));
    when(productReader.getProductByName(productName)).thenReturn(Optional.of(product));
    when(organizationProductReader.hasCurrentlyEnabledAssignment(
            organizationId, productName, LocalDate.now()))
        .thenReturn(true);

    OrganizationProductDTO result =
        organizationProductService.checkEligibility(organizationId, productName);

    assertEquals(organizationId, result.getOrganization().getId());
    assertEquals(productId, result.getProduct().getId());
    assertEquals(productName, result.getProduct().getName());
    assertEquals(OrganizationStatus.ACTIVE, result.getOrganization().getStatus());
    assertTrue(result.isEnabled());
    assertTrue(result.isEligible());
  }

  @Test
  void checkEligibilityRequiresActiveOrganizationEvenWithCurrentAssignment() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    String productName = "Product";
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).status(OrganizationStatus.SUSPENDED).build();
    ProductDTO product = ProductDTO.builder().id(productId).name(productName).build();
    when(organizationReader.getOrganizationById(organizationId))
        .thenReturn(Optional.of(organization));
    when(productReader.getProductByName(productName)).thenReturn(Optional.of(product));
    when(organizationProductReader.hasCurrentlyEnabledAssignment(
            organizationId, productName, LocalDate.now()))
        .thenReturn(true);

    OrganizationProductDTO result =
        organizationProductService.checkEligibility(organizationId, productName);

    assertEquals(OrganizationStatus.SUSPENDED, result.getOrganization().getStatus());
    assertTrue(result.isEnabled());
    assertFalse(result.isEligible());
  }

  @Test
  void checkEligibilityReturnsNotEnabledWithoutCurrentAssignment() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    String productName = "Product";
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).status(OrganizationStatus.ACTIVE).build();
    ProductDTO product = ProductDTO.builder().id(productId).name(productName).build();
    when(organizationReader.getOrganizationById(organizationId))
        .thenReturn(Optional.of(organization));
    when(productReader.getProductByName(productName)).thenReturn(Optional.of(product));
    when(organizationProductReader.hasCurrentlyEnabledAssignment(
            organizationId, productName, LocalDate.now()))
        .thenReturn(false);

    OrganizationProductDTO result =
        organizationProductService.checkEligibility(organizationId, productName);

    assertFalse(result.isEnabled());
    assertFalse(result.isEligible());
  }

  @Test
  void checkEligibilityRejectsUnknownOrganizationBeforeLookingUpProduct() {
    UUID organizationId = UUID.randomUUID();
    String productName = "Product";
    when(organizationReader.getOrganizationById(organizationId)).thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> organizationProductService.checkEligibility(organizationId, productName));

    assertEquals(EntitiesException.ORGANIZATION, exception.getEntity());
    assertEquals(organizationId, exception.getRequestId());
    verifyNoInteractions(productReader, organizationProductReader);
  }

  @Test
  void checkEligibilityRejectsUnknownProduct() {
    UUID organizationId = UUID.randomUUID();
    String productName = "Missing product";
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).status(OrganizationStatus.ACTIVE).build();
    when(organizationReader.getOrganizationById(organizationId))
        .thenReturn(Optional.of(organization));
    when(productReader.getProductByName(productName)).thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> organizationProductService.checkEligibility(organizationId, productName));

    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    assertEquals(productName, exception.getRequestId());
    verifyNoInteractions(organizationProductReader);
  }

  @Test
  void enableOrganizationProductCreatesAssignmentAndPublishesEvent() {
    OrganizationProductDTO request = request();
    OrganizationProductDTO created =
        existingAssignment(
            request, ProductStatus.ENABLED, request.getStartDate(), request.getEndDate());
    created.setSendEvent(true);
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.empty());
    when(organizationProductWriter.createNewEnabledOrganizationProduct(request))
        .thenReturn(created);
    when(organizationProductReader.getOrganizationProductById(created.getId())).thenReturn(created);

    OrganizationProductDTO result = organizationProductService.enableOrganizationProduct(request);

    assertSame(created, result);
    InOrder inOrder =
        inOrder(
            organizationReader,
            productReader,
            organizationProductReader,
            organizationProductWriter,
            outboxEventService);
    inOrder.verify(organizationReader).getOrganizationById(request.getOrganization().getId());
    inOrder.verify(productReader).getProductById(request.getProduct().getId());
    inOrder
        .verify(organizationProductReader)
        .findOrganizationProductByOrganizationIdAndProductId(request);
    inOrder.verify(organizationProductWriter).createNewEnabledOrganizationProduct(request);
    inOrder.verify(organizationProductReader).getOrganizationProductById(created.getId());
    inOrder.verify(outboxEventService).saveOrganizationProductEnabled(created);
  }

  @Test
  void enableOrganizationProductLeavesExistingAssignmentUnchangedWhenDatesMatch() {
    OrganizationProductDTO request = request();
    OrganizationProductDTO existing =
        existingAssignment(
            request, ProductStatus.ENABLED, request.getStartDate(), request.getEndDate());
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.of(existing));
    when(organizationProductReader.getOrganizationProductById(existing.getId()))
        .thenReturn(existing);

    OrganizationProductDTO result = organizationProductService.enableOrganizationProduct(request);

    assertSame(existing, result);
    verifyNoInteractions(organizationProductWriter, outboxEventService);
  }

  @Test
  void enableOrganizationProductLeavesNoExpiryAssignmentUnchanged() {
    OrganizationProductDTO request = request();
    request.setEndDate(null);
    OrganizationProductDTO existing =
        existingAssignment(request, ProductStatus.ENABLED, request.getStartDate(), null);
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.of(existing));
    when(organizationProductReader.getOrganizationProductById(existing.getId()))
        .thenReturn(existing);

    OrganizationProductDTO result = organizationProductService.enableOrganizationProduct(request);

    assertSame(existing, result);
    verifyNoInteractions(organizationProductWriter, outboxEventService);
  }

  @Test
  void enableOrganizationProductUpdatesDatesAndPublishesEventForExistingAssignment() {
    OrganizationProductDTO request = request();
    OrganizationProductDTO existing =
        existingAssignment(
            request,
            ProductStatus.ENABLED,
            request.getStartDate().minusDays(1),
            request.getEndDate().plusDays(1));
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.of(existing));
    when(organizationProductReader.getOrganizationProductById(existing.getId()))
        .thenReturn(existing);

    OrganizationProductDTO result = organizationProductService.enableOrganizationProduct(request);

    assertSame(existing, result);
    assertEquals(request.getStartDate(), result.getStartDate());
    assertEquals(request.getEndDate(), result.getEndDate());
    assertEquals(ProductStatus.ENABLED, result.getStatus());
    InOrder inOrder =
        inOrder(organizationProductWriter, organizationProductReader, outboxEventService);
    inOrder.verify(organizationProductWriter).enableOrganizationProduct(existing);
    inOrder.verify(organizationProductReader).getOrganizationProductById(existing.getId());
    inOrder.verify(outboxEventService).saveOrganizationProductEnabled(existing);
  }

  @Test
  void enableOrganizationProductReenablesDisabledAssignment() {
    OrganizationProductDTO request = request();
    OrganizationProductDTO existing =
        existingAssignment(
            request, ProductStatus.DISABLED, request.getStartDate(), request.getEndDate());
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.of(existing));
    when(organizationProductReader.getOrganizationProductById(existing.getId()))
        .thenReturn(existing);

    OrganizationProductDTO result = organizationProductService.enableOrganizationProduct(request);

    assertSame(existing, result);
    assertEquals(ProductStatus.ENABLED, result.getStatus());
    verify(organizationProductWriter).enableOrganizationProduct(existing);
    verify(outboxEventService).saveOrganizationProductEnabled(existing);
  }

  @Test
  void enableOrganizationProductRejectsEndDateBeforeStartDate() {
    OrganizationProductDTO request = request();
    request.setEndDate(request.getStartDate().minusDays(1));

    assertThrows(
        ValidationRequestException.class,
        () -> organizationProductService.enableOrganizationProduct(request));

    verifyNoInteractions(
        organizationReader,
        productReader,
        organizationProductReader,
        organizationProductWriter,
        outboxEventService);
  }

  @Test
  void enableOrganizationProductRejectsEndDateEqualToStartDate() {
    OrganizationProductDTO request = request();
    request.setEndDate(request.getStartDate());

    assertThrows(
        ValidationRequestException.class,
        () -> organizationProductService.enableOrganizationProduct(request));

    verifyNoInteractions(
        organizationReader,
        productReader,
        organizationProductReader,
        organizationProductWriter,
        outboxEventService);
  }

  @Test
  void enableOrganizationProductRejectsUnknownOrganization() {
    OrganizationProductDTO request = request();
    when(organizationReader.getOrganizationById(request.getOrganization().getId()))
        .thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> organizationProductService.enableOrganizationProduct(request));

    assertEquals(EntitiesException.ORGANIZATION, exception.getEntity());
    assertEquals(request.getOrganization().getId(), exception.getRequestId());
    verifyNoInteractions(
        productReader,
        organizationProductReader,
        organizationProductWriter,
        outboxEventService);
  }

  @Test
  void enableOrganizationProductRejectsUnknownProduct() {
    OrganizationProductDTO request = request();
    when(organizationReader.getOrganizationById(request.getOrganization().getId()))
        .thenReturn(Optional.of(request.getOrganization()));
    when(productReader.getProductById(request.getProduct().getId())).thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> organizationProductService.enableOrganizationProduct(request));

    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    assertEquals(request.getProduct().getId(), exception.getRequestId());
    verifyNoInteractions(organizationProductReader, organizationProductWriter, outboxEventService);
  }

  @Test
  void disableOrganizationProductUpdatesAssignmentAndPublishesEvent() {
    OrganizationProductDTO request = request();
    OrganizationProductDTO existing =
        existingAssignment(
            request, ProductStatus.ENABLED, request.getStartDate(), request.getEndDate());
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.of(existing));
    when(organizationProductReader.getOrganizationProductById(existing.getId()))
        .thenReturn(existing);

    organizationProductService.disableOrganizationProduct(request);

    InOrder inOrder =
        inOrder(
            organizationReader,
            productReader,
            organizationProductReader,
            organizationProductWriter,
            outboxEventService);
    inOrder.verify(organizationReader).getOrganizationById(request.getOrganization().getId());
    inOrder.verify(productReader).getProductById(request.getProduct().getId());
    inOrder
        .verify(organizationProductReader)
        .findOrganizationProductByOrganizationIdAndProductId(request);
    inOrder.verify(organizationProductWriter).disableOrganizationProduct(existing);
    inOrder.verify(organizationProductReader).getOrganizationProductById(existing.getId());
    inOrder.verify(outboxEventService).saveOrganizationProductDisabled(existing);
  }

  @Test
  void disableOrganizationProductLeavesAlreadyDisabledAssignmentUnchanged() {
    OrganizationProductDTO request = request();
    OrganizationProductDTO existing =
        existingAssignment(
            request, ProductStatus.DISABLED, request.getStartDate(), request.getEndDate());
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.of(existing));

    organizationProductService.disableOrganizationProduct(request);

    verifyNoInteractions(organizationProductWriter, outboxEventService);
  }

  @Test
  void disableOrganizationProductRejectsFutureStartDate() {
    OrganizationProductDTO request = request();
    OrganizationProductDTO existing =
        existingAssignment(
            request,
            ProductStatus.ENABLED,
            LocalDate.now().plusDays(2),
            LocalDate.now().plusDays(30));
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.of(existing));

    assertThrows(
        ConflictValueException.class,
        () -> organizationProductService.disableOrganizationProduct(request));

    verifyNoInteractions(organizationProductWriter, outboxEventService);
  }

  @Test
  void disableOrganizationProductIsIdempotentWhenAssignmentIsMissing() {
    OrganizationProductDTO request = request();
    allowOrganizationAndProduct(request);
    when(organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(request))
        .thenReturn(Optional.empty());

    organizationProductService.disableOrganizationProduct(request);

    verifyNoInteractions(organizationProductWriter, outboxEventService);
  }

  @Test
  void listOrganizationProductsReturnsReaderResults() {
    OrganizationProductDTO filter = request();
    OrganizationProductDTO assignment =
        existingAssignment(
            filter, ProductStatus.ENABLED, filter.getStartDate(), filter.getEndDate());
    when(organizationReader.getOrganizationById(filter.getOrganization().getId()))
        .thenReturn(Optional.of(filter.getOrganization()));
    when(organizationProductReader.listOrganizationProducts(filter))
        .thenReturn(List.of(assignment));

    List<OrganizationProductDTO> result =
        organizationProductService.listOrganizationProducts(filter);

    assertSame(assignment, result.get(0));
    verify(organizationProductReader).listOrganizationProducts(filter);
  }

  private void allowOrganizationAndProduct(OrganizationProductDTO request) {
    when(organizationReader.getOrganizationById(request.getOrganization().getId()))
        .thenReturn(Optional.of(request.getOrganization()));
    when(productReader.getProductById(request.getProduct().getId()))
        .thenReturn(Optional.of(request.getProduct()));
  }

  private OrganizationProductDTO request() {
    LocalDate startDate = LocalDate.now();
    return OrganizationProductDTO.builder()
        .organization(OrganizationDTO.builder().id(UUID.randomUUID()).build())
        .product(ProductDTO.builder().id(UUID.randomUUID()).build())
        .startDate(startDate)
        .endDate(startDate.plusDays(30))
        .build();
  }

  private OrganizationProductDTO existingAssignment(
      OrganizationProductDTO request,
      ProductStatus status,
      LocalDate startDate,
      LocalDate endDate) {
    return OrganizationProductDTO.builder()
        .id(UUID.randomUUID())
        .organization(request.getOrganization())
        .product(request.getProduct())
        .status(status)
        .startDate(startDate)
        .endDate(endDate)
        .build();
  }
}
