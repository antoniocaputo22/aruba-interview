package it.aruba.accountservice.writer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.mapper.OrganizationMapper;
import it.aruba.accountservice.mapper.OrganizationProductMapper;
import it.aruba.accountservice.mapper.ProductMapper;
import it.aruba.accountservice.repository.OrganizationProductRepository;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class OrganizationProductWriterTest {

  @Mock private OrganizationProductRepository organizationProductRepository;

  private OrganizationProductWriter organizationProductWriter;

  @BeforeEach
  void setUp() {
    OrganizationProductMapper mapper = Mappers.getMapper(OrganizationProductMapper.class);
    ReflectionTestUtils.setField(
        mapper, "organizationMapper", Mappers.getMapper(OrganizationMapper.class));
    ReflectionTestUtils.setField(mapper, "productMapper", Mappers.getMapper(ProductMapper.class));
    organizationProductWriter = new OrganizationProductWriter(organizationProductRepository, mapper);
  }

  @Test
  void createNewEnabledOrganizationProductMapsSavesAndReturnsCreatedAssignment() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    LocalDate startDate = LocalDate.now();
    LocalDate endDate = startDate.plusDays(30);
    OrganizationProductDTO request =
        OrganizationProductDTO.builder()
            .organization(OrganizationDTO.builder().id(organizationId).build())
            .product(ProductDTO.builder().id(productId).build())
            .startDate(startDate)
            .endDate(endDate)
            .build();
    Organization organization = new Organization();
    organization.setId(organizationId);
    Product product = new Product();
    product.setId(productId);
    product.setName("Writer test product");
    OrganizationProduct saved =
        entity(UUID.randomUUID(), organization, product, startDate, endDate);
    when(organizationProductRepository.save(any(OrganizationProduct.class))).thenReturn(saved);

    OrganizationProductDTO result =
        organizationProductWriter.createNewEnabledOrganizationProduct(request);

    ArgumentCaptor<OrganizationProduct> entityCaptor =
        ArgumentCaptor.forClass(OrganizationProduct.class);
    verify(organizationProductRepository).save(entityCaptor.capture());
    OrganizationProduct converted = entityCaptor.getValue();
    assertEquals(organizationId, converted.getOrganization().getId());
    assertEquals(productId, converted.getProduct().getId());
    assertEquals(ProductStatus.ENABLED, converted.getStatus());
    assertEquals(startDate, converted.getStartDate());
    assertEquals(endDate, converted.getEndDate());
    assertEquals(saved.getId(), result.getId());
    assertEquals(organizationId, result.getOrganization().getId());
    assertEquals(productId, result.getProduct().getId());
    assertEquals(ProductStatus.ENABLED, result.getStatus());
    assertEquals(startDate, result.getStartDate());
    assertEquals(endDate, result.getEndDate());
    org.junit.jupiter.api.Assertions.assertTrue(result.isSendEvent());
  }

  @Test
  void enableOrganizationProductUpdatesStatusAndDates() {
    UUID id = UUID.randomUUID();
    LocalDate startDate = LocalDate.now();
    LocalDate endDate = startDate.plusDays(30);
    OrganizationProductDTO assignment =
        OrganizationProductDTO.builder()
            .id(id)
            .status(ProductStatus.DISABLED)
            .startDate(startDate)
            .endDate(endDate)
            .build();

    organizationProductWriter.enableOrganizationProduct(assignment);

    verify(organizationProductRepository)
        .updateStatusById(id, ProductStatus.ENABLED, startDate, endDate);
  }

  @Test
  void disableOrganizationProductSetsDisabledStatusAndCurrentEndDate() {
    UUID id = UUID.randomUUID();
    OrganizationProductDTO assignment = OrganizationProductDTO.builder().id(id).build();
    LocalDate today = LocalDate.now();

    organizationProductWriter.disableOrganizationProduct(assignment);

    verify(organizationProductRepository)
        .updateStatusById(eq(id), eq(ProductStatus.DISABLED), isNull(), eq(today));
  }

  private OrganizationProduct entity(
      UUID id,
      Organization organization,
      Product product,
      LocalDate startDate,
      LocalDate endDate) {
    OrganizationProduct entity = new OrganizationProduct();
    entity.setId(id);
    entity.setOrganization(organization);
    entity.setProduct(product);
    entity.setStatus(ProductStatus.ENABLED);
    entity.setStartDate(startDate);
    entity.setEndDate(endDate);
    return entity;
  }
}
