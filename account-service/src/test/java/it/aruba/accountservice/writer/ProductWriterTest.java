package it.aruba.accountservice.writer;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertThrows;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.mapper.ProductMapper;
import it.aruba.accountservice.repository.ProductRepository;
import java.util.UUID;
import it.aruba.accountservice.exception.ConflictValueException;
import org.springframework.dao.DataIntegrityViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductWriterTest {

  @Mock private ProductRepository productRepository;
  @Mock private ProductMapper productMapper;

  @InjectMocks private ProductWriter productWriter;

  @Test
  void saveProductMapsPersistsAndMapsSavedEntity() {
    ProductDTO input = ProductDTO.builder().name("Product").build();
    Product entity = new Product();
    Product saved = new Product();
    ProductDTO result = ProductDTO.builder().id(UUID.randomUUID()).build();
    when(productMapper.convertToEntity(input)).thenReturn(entity);
    when(productRepository.save(entity)).thenReturn(saved);
    when(productMapper.convertToDTO(saved)).thenReturn(result);

    assertSame(result, productWriter.saveProduct(input));

    verify(productMapper).convertToEntity(input);
    verify(productRepository).save(entity);
    verify(productMapper).convertToDTO(saved);
  }

  @Test
  void deleteProductTranslatesReferentialIntegrityViolationToConflict() {
    UUID productId = UUID.randomUUID();
    org.mockito.Mockito.doThrow(new DataIntegrityViolationException("foreign key"))
        .when(productRepository)
        .deleteById(productId);

    assertThrows(ConflictValueException.class, () -> productWriter.deleteProduct(productId));
  }
}
