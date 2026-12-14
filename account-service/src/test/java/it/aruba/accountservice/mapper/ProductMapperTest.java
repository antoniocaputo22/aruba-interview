package it.aruba.accountservice.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.model.CreateProductRequest;
import it.aruba.accountservice.model.UpdateProductRequest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class ProductMapperTest {

  private final ProductMapper mapper = Mappers.getMapper(ProductMapper.class);

  @Test
  void convertsCreateRequestAndProductEntity() {
    ProductDTO created = mapper.convertToDTO(new CreateProductRequest("Product", "Description"));
    assertNull(created.getId());
    assertEquals("Product", created.getName());
    assertEquals("Description", created.getDescription());
    assertNull(created.getStatus());

    UUID id = UUID.randomUUID();
    Product entity = new Product();
    entity.setId(id);
    entity.setName("Stored");
    entity.setDescription("Stored description");
    ProductDTO converted = mapper.convertToDTO(entity);
    assertEquals(id, converted.getId());
    assertEquals("Stored", converted.getName());
    assertEquals("Stored description", converted.getDescription());
  }

  @Test
  void convertsUpdateRequestAndPagedProducts() {
    UUID id = UUID.randomUUID();
    ProductDTO updated =
        mapper.convertToDTO(id, new UpdateProductRequest("Updated", "New description"));
    assertEquals(id, updated.getId());
    assertEquals("Updated", updated.getName());
    assertEquals("New description", updated.getDescription());
    assertNull(updated.getStatus());

    var response =
        mapper.convertToCollectionResponse(
            new PageImpl<>(
                List.of(ProductDTO.builder().name("Item").build()), PageRequest.of(1, 2), 3));
    assertEquals(1, response.getItems().size());
    assertEquals("Item", response.getItems().get(0).getName());
    assertEquals(1, response.getPage());
    assertEquals(3, response.getTotalElements());
  }
}
