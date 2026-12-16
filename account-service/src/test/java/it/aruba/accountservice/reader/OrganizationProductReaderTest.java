package it.aruba.accountservice.reader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.mapper.OrganizationMapper;
import it.aruba.accountservice.mapper.OrganizationProductMapper;
import it.aruba.accountservice.mapper.ProductMapper;
import it.aruba.accountservice.repository.OrganizationProductRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrganizationProductReaderTest {

  @Mock private OrganizationProductRepository organizationProductRepository;

  private OrganizationProductReader organizationProductReader;

  @BeforeEach
  void setUp() {
    OrganizationProductMapper mapper = Mappers.getMapper(OrganizationProductMapper.class);
    ReflectionTestUtils.setField(
        mapper, "organizationMapper", Mappers.getMapper(OrganizationMapper.class));
    ReflectionTestUtils.setField(mapper, "productMapper", Mappers.getMapper(ProductMapper.class));
    organizationProductReader = new OrganizationProductReader(organizationProductRepository, mapper);
  }

  @Test
  void findOrganizationProductByOrganizationIdAndProductIdMapsRepositoryResult() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    OrganizationProduct entity = entity(organizationId, productId);
    OrganizationProductDTO filter =
        OrganizationProductDTO.builder()
            .organization(OrganizationDTO.builder().id(organizationId).build())
            .product(ProductDTO.builder().id(productId).build())
            .build();
    when(organizationProductRepository.findByOrganizationIdAndProductId(organizationId, productId))
        .thenReturn(Optional.of(entity));

    Optional<OrganizationProductDTO> result =
        organizationProductReader.findOrganizationProductByOrganizationIdAndProductId(filter);

    assertEquals(entity.getId(), result.orElseThrow().getId());
    assertEquals(organizationId, result.orElseThrow().getOrganization().getId());
    assertEquals(productId, result.orElseThrow().getProduct().getId());
    verify(organizationProductRepository)
        .findByOrganizationIdAndProductId(organizationId, productId);
  }

  @Test
  void listOrganizationProductsFiltersAndMapsRepositoryResults() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    OrganizationProduct entity = entity(organizationId, productId);
    OrganizationProductDTO filter =
        OrganizationProductDTO.builder()
            .organization(OrganizationDTO.builder().id(organizationId).build())
            .status(ProductStatus.ENABLED)
            .build();
    when(organizationProductRepository.findAll(any(Specification.class))).thenReturn(List.of(entity));

    List<OrganizationProductDTO> result =
        organizationProductReader.listOrganizationProducts(filter);

    assertEquals(1, result.size());
    assertEquals(entity.getId(), result.get(0).getId());
    assertEquals(organizationId, result.get(0).getOrganization().getId());
    assertEquals(productId, result.get(0).getProduct().getId());
    assertEquals(ProductStatus.ENABLED, result.get(0).getStatus());
    verify(organizationProductRepository).findAll(any(Specification.class));
  }

  @Test
  void getOrganizationProductByIdMapsRepositoryResult() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    OrganizationProduct entity = entity(organizationId, productId);
    when(organizationProductRepository.findById(entity.getId())).thenReturn(Optional.of(entity));

    OrganizationProductDTO result =
        organizationProductReader.getOrganizationProductById(entity.getId());

    assertEquals(entity.getId(), result.getId());
    assertEquals(organizationId, result.getOrganization().getId());
    assertEquals(productId, result.getProduct().getId());
  }

  @Test
  void getOrganizationProductByIdThrowsWhenMissing() {
    UUID id = UUID.randomUUID();
    when(organizationProductRepository.findById(id)).thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(
            EntityNotFoundException.class,
            () -> organizationProductReader.getOrganizationProductById(id));

    assertEquals(EntitiesException.ORGANIZATION_PRODUCT, exception.getEntity());
    assertEquals(id, exception.getRequestId());
  }

  @Test
  void hasCurrentlyEnabledAssignmentFindsByProductNameWithinInclusiveDates() {
    UUID organizationId = UUID.randomUUID();
    String productName = "Reader test product";
    LocalDate today = LocalDate.now();
    when(
            organizationProductRepository
                .existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                    organizationId, productName, ProductStatus.ENABLED, today, today))
        .thenReturn(true);

    boolean result =
        organizationProductReader.hasCurrentlyEnabledAssignment(
            organizationId, productName, today);

    assertEquals(true, result);
    verify(organizationProductRepository)
        .existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            organizationId, productName, ProductStatus.ENABLED, today, today);
  }

  @Test
  void hasCurrentlyEnabledAssignmentFindsProductWithoutExpiryByName() {
    UUID organizationId = UUID.randomUUID();
    String productName = "Reader test product";
    LocalDate today = LocalDate.now();
    when(
            organizationProductRepository
                .existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                    organizationId, productName, ProductStatus.ENABLED, today, today))
        .thenReturn(false);
    when(
            organizationProductRepository
                .existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateIsNull(
                    organizationId, productName, ProductStatus.ENABLED, today))
        .thenReturn(true);

    boolean result =
        organizationProductReader.hasCurrentlyEnabledAssignment(
            organizationId, productName, today);

    assertEquals(true, result);
    verify(organizationProductRepository)
        .existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateIsNull(
            organizationId, productName, ProductStatus.ENABLED, today);
  }

  private OrganizationProduct entity(UUID organizationId, UUID productId) {
    Organization organization = new Organization();
    organization.setId(organizationId);
    Product product = new Product();
    product.setId(productId);
    product.setName("Reader test product");

    OrganizationProduct entity = new OrganizationProduct();
    entity.setId(UUID.randomUUID());
    entity.setOrganization(organization);
    entity.setProduct(product);
    entity.setStatus(ProductStatus.ENABLED);
    entity.setStartDate(LocalDate.now());
    entity.setEndDate(LocalDate.now().plusDays(30));
    return entity;
  }
}
