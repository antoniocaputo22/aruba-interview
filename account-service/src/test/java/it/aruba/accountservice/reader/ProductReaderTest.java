package it.aruba.accountservice.reader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.mapper.ProductMapper;
import it.aruba.accountservice.repository.ProductRepository;
import it.aruba.accountservice.repository.OrganizationProductRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class ProductReaderTest {

  @Mock private ProductRepository productRepository;
  @Mock private OrganizationProductRepository organizationProductRepository;
  @Mock private ProductMapper productMapper;

  @InjectMocks private ProductReader productReader;

  @Test
  void getProductByNameMapsPresentEntity() {
    Product entity = new Product();
    ProductDTO dto = ProductDTO.builder().name("Product").build();
    when(productRepository.findByName("Product")).thenReturn(Optional.of(entity));
    when(productMapper.convertToDTO(entity)).thenReturn(dto);

    assertSame(dto, productReader.getProductByName("Product").orElseThrow());
  }

  @Test
  void getProductByIdReturnsEmptyWhenMissing() {
    UUID id = UUID.randomUUID();
    when(productRepository.findById(id)).thenReturn(Optional.empty());

    assertEquals(Optional.empty(), productReader.getProductById(id));
  }

  @Test
  void listProductsPagesAndMapsEntities() {
    Product entity = new Product();
    ProductDTO dto = ProductDTO.builder().id(UUID.randomUUID()).build();
    Page<Product> entities = new PageImpl<>(List.of(entity));
    when(productRepository.findAll(eq(PageRequest.of(1, 3)))).thenReturn(entities);
    when(productMapper.convertToDTO(entity)).thenReturn(dto);

    Page<ProductDTO> result = productReader.listProducts(1, 3);

    assertEquals(List.of(dto), result.getContent());
    verify(productRepository).findAll(PageRequest.of(1, 3));
  }
}
