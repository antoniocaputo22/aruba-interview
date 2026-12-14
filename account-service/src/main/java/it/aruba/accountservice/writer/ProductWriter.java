package it.aruba.accountservice.writer;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.mapper.ProductMapper;
import it.aruba.accountservice.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.dao.DataIntegrityViolationException;
import it.aruba.accountservice.exception.ConflictValueException;

@Component
@RequiredArgsConstructor
public class ProductWriter {

  private final ProductRepository productRepository;
  private final ProductMapper productMapper;

  public ProductDTO saveProduct(ProductDTO productDTO) {
    Product productEntity = productMapper.convertToEntity(productDTO);
    Product createdProduct = productRepository.save(productEntity);
    return productMapper.convertToDTO(createdProduct);
  }

  public void deleteProduct(java.util.UUID id) {
    try {
      productRepository.deleteById(id);
    } catch (DataIntegrityViolationException exception) {
      throw new ConflictValueException(
          id, "Product is assigned to one or more organizations.");
    }
  }
}
