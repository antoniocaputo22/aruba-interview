package it.aruba.accountservice.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.aruba.accountservice.dto.OrganizationProductDTO;
import it.aruba.accountservice.dto.OrganizationDTO;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.OrganizationStatus;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.model.EnableProductRequest;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

class OrganizationProductMapperTest {

  private OrganizationProductMapper mapper;

  @BeforeEach
  void setUp() {
    mapper = Mappers.getMapper(OrganizationProductMapper.class);
    ReflectionTestUtils.setField(mapper, "organizationMapper", Mappers.getMapper(OrganizationMapper.class));
    ReflectionTestUtils.setField(mapper, "productMapper", Mappers.getMapper(ProductMapper.class));
  }

  @Test
  void mapsEnableRequestIdentifiersAndDates() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    LocalDate start = LocalDate.now();
    LocalDate end = start.plusDays(10);

    OrganizationProductDTO dto =
        mapper.convertToDTO(
            organizationId, productId, new EnableProductRequest(start).endDate(end));

    assertEquals(organizationId, dto.getOrganization().getId());
    assertEquals(productId, dto.getProduct().getId());
    assertEquals(start, dto.getStartDate());
    assertEquals(end, dto.getEndDate());
  }

  @Test
  void mapsCreatedEntityAndMarksItForEventEmission() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    Organization organization = new Organization();
    organization.setId(organizationId);
    Product product = new Product();
    product.setId(productId);
    product.setName("Product");
    OrganizationProduct entity = new OrganizationProduct();
    entity.setId(UUID.randomUUID());
    entity.setOrganization(organization);
    entity.setProduct(product);
    entity.setStartDate(LocalDate.now());
    entity.setStatus(ProductStatus.ENABLED);

    OrganizationProductDTO dto = mapper.convertToCreatedDTO(entity);

    assertEquals(organizationId, dto.getOrganization().getId());
    assertEquals(productId, dto.getProduct().getId());
    assertEquals("Product", dto.getProduct().getName());
    assertEquals(ProductStatus.ENABLED, dto.getStatus());
    assertTrue(dto.isSendEvent());
  }

  @Test
  void mapsEligibilityWithResolvedProductAndRetainsProductIdInResponse() {
    UUID organizationId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    OrganizationDTO organization =
        OrganizationDTO.builder().id(organizationId).status(OrganizationStatus.ACTIVE).build();
    ProductDTO product = ProductDTO.builder().id(productId).name("Product").build();

    OrganizationProductDTO dto =
        mapper.convertToEligibilityDTO(organization, product, true, true);

    assertEquals(productId, dto.getProduct().getId());
    assertEquals("Product", dto.getProduct().getName());
    assertEquals(productId, mapper.convertToEligibilityResponse(dto).getProductId());
  }
}
