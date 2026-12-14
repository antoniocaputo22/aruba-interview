package it.aruba.accountservice.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.ConflictValueException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.reader.ProductReader;
import it.aruba.accountservice.writer.ProductWriter;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;

@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

  @Mock private ProductReader productReader;
  @Mock private ProductWriter productWriter;

  @InjectMocks private ProductServiceImpl productService;

  @Test
  void createProductSavesWhenNameIsAvailable() {
    ProductDTO request = ProductDTO.builder().name("Product").description("Description").build();
    ProductDTO saved = ProductDTO.builder().id(UUID.randomUUID()).name("Product").build();
    when(productReader.getProductByName("Product")).thenReturn(Optional.empty());
    when(productWriter.saveProduct(request)).thenReturn(saved);

    ProductDTO result = productService.createProduct(request);

    assertSame(saved, result);
    InOrder inOrder = inOrder(productReader, productWriter);
    inOrder.verify(productReader).getProductByName("Product");
    inOrder.verify(productWriter).saveProduct(request);
  }

  @Test
  void createProductRejectsDuplicateNameWithoutWriting() {
    UUID existingId = UUID.randomUUID();
    ProductDTO request = ProductDTO.builder().name("Duplicate").build();
    when(productReader.getProductByName("Duplicate"))
        .thenReturn(Optional.of(ProductDTO.builder().id(existingId).build()));

    EntityAlreadyExistException exception =
        assertThrows(EntityAlreadyExistException.class, () -> productService.createProduct(request));

    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    assertEquals(existingId, exception.getEntityId());
    verifyNoInteractions(productWriter);
  }

  @Test
  void getProductReturnsMatchingProduct() {
    UUID productId = UUID.randomUUID();
    ProductDTO product = ProductDTO.builder().id(productId).name("Product").build();
    when(productReader.getProductById(productId)).thenReturn(Optional.of(product));

    assertSame(product, productService.getProductById(productId));
  }

  @Test
  void getProductRejectsUnknownId() {
    UUID productId = UUID.randomUUID();
    when(productReader.getProductById(productId)).thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(EntityNotFoundException.class, () -> productService.getProductById(productId));

    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    assertEquals(productId, exception.getRequestId());
  }

  @Test
  void listProductsReturnsReaderPage() {
    Page<ProductDTO> page = Page.empty();
    when(productReader.listProducts(1, 10)).thenReturn(page);

    assertSame(page, productService.listProducts(1, 10));
  }

  @Test
  void updateProductSavesWhenNameIsUnclaimed() {
    UUID productId = UUID.randomUUID();
    ProductDTO update = ProductDTO.builder().id(productId).name("Updated").build();
    ProductDTO existing = ProductDTO.builder().id(productId).name("Old").build();
    when(productReader.getProductById(productId)).thenReturn(Optional.of(existing));
    when(productReader.getProductByName("Updated")).thenReturn(Optional.empty());
    when(productWriter.saveProduct(update)).thenReturn(update);

    assertSame(update, productService.updateProduct(update));
  }

  @Test
  void updateProductAllowsKeepingItsOwnName() {
    UUID productId = UUID.randomUUID();
    ProductDTO update = ProductDTO.builder().id(productId).name("Product").build();
    ProductDTO existing = ProductDTO.builder().id(productId).name("Product").build();
    when(productReader.getProductById(productId)).thenReturn(Optional.of(existing));
    when(productReader.getProductByName("Product")).thenReturn(Optional.of(existing));
    when(productWriter.saveProduct(update)).thenReturn(update);

    assertSame(update, productService.updateProduct(update));
  }

  @Test
  void updateProductRejectsNameOwnedByAnotherProduct() {
    UUID productId = UUID.randomUUID();
    UUID otherProductId = UUID.randomUUID();
    ProductDTO update = ProductDTO.builder().id(productId).name("Taken").build();
    when(productReader.getProductById(productId))
        .thenReturn(Optional.of(ProductDTO.builder().id(productId).build()));
    when(productReader.getProductByName("Taken"))
        .thenReturn(Optional.of(ProductDTO.builder().id(otherProductId).build()));

    EntityAlreadyExistException exception =
        assertThrows(EntityAlreadyExistException.class, () -> productService.updateProduct(update));

    assertEquals(otherProductId, exception.getEntityId());
    verifyNoInteractions(productWriter);
  }

  @Test
  void deleteProductValidatesAndDeletesWhenUnassigned() {
    UUID productId = UUID.randomUUID();
    when(productReader.getProductByIdForUpdate(productId))
        .thenReturn(Optional.of(ProductDTO.builder().id(productId).build()));
    when(productReader.hasOrganizationAssignments(productId)).thenReturn(false);

    productService.deleteProduct(productId);

    InOrder inOrder = inOrder(productReader, productWriter);
    inOrder.verify(productReader).getProductByIdForUpdate(productId);
    inOrder.verify(productReader).hasOrganizationAssignments(productId);
    inOrder.verify(productWriter).deleteProduct(productId);
  }

  @Test
  void deleteProductRejectsMissingProduct() {
    UUID productId = UUID.randomUUID();
    when(productReader.getProductByIdForUpdate(productId)).thenReturn(Optional.empty());

    EntityNotFoundException exception =
        assertThrows(EntityNotFoundException.class, () -> productService.deleteProduct(productId));

    assertEquals(EntitiesException.PRODUCT, exception.getEntity());
    verifyNoInteractions(productWriter);
  }

  @Test
  void deleteProductRejectsProductWithAssignments() {
    UUID productId = UUID.randomUUID();
    when(productReader.getProductByIdForUpdate(productId))
        .thenReturn(Optional.of(ProductDTO.builder().id(productId).build()));
    when(productReader.hasOrganizationAssignments(productId)).thenReturn(true);

    assertThrows(ConflictValueException.class, () -> productService.deleteProduct(productId));

    verifyNoInteractions(productWriter);
  }
}
