package it.aruba.accountservice.service.impl;

import static it.aruba.accountservice.validator.ProductValidator.validateExistingProduct;
import static it.aruba.accountservice.validator.ProductValidator.validateProductExists;
import static it.aruba.accountservice.validator.ProductValidator.validateProductNameAvailable;
import static it.aruba.accountservice.validator.ProductValidator.validateProductCanBeDeleted;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.reader.ProductReader;
import it.aruba.accountservice.service.ProductService;
import it.aruba.accountservice.writer.ProductWriter;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductServiceImpl implements ProductService {

  private final ProductReader productReader;
  private final ProductWriter productWriter;

  @Override
  @Transactional
  public ProductDTO createProduct(ProductDTO productDTO) {
    Optional<ProductDTO> existingProduct = productReader.getProductByName(productDTO.getName());
    validateExistingProduct(existingProduct);
    ProductDTO createdProduct = productWriter.saveProduct(productDTO);
    log.info("Product with name {} created successfully.", productDTO.getName());
    return createdProduct;
  }

  @Override
  public ProductDTO getProductById(UUID id) {
    Optional<ProductDTO> product = productReader.getProductById(id);
    validateProductExists(product.isEmpty(), id);
    log.info("Product with id {} retrieved successfully.", id);
    return product.get();
  }

  @Override
  public Page<ProductDTO> listProducts(Integer page, Integer size) {
    Page<ProductDTO> products = productReader.listProducts(page, size);
    log.info(
        "Products retrieved successfully. Page: {}, Size: {}, Total Elements: {}",
        products.getNumber(),
        products.getSize(),
        products.getTotalElements());
    return products;
  }

  @Override
  @Transactional
  public ProductDTO updateProduct(ProductDTO productToUpdate) {
    ProductDTO existingProduct = getProductById(productToUpdate.getId());
    Optional<ProductDTO> productWithName = productReader.getProductByName(productToUpdate.getName());
    validateProductNameAvailable(productWithName, existingProduct.getId());
    ProductDTO updatedProduct = productWriter.saveProduct(productToUpdate);
    log.info("Product with id {} updated successfully.", updatedProduct.getId());
    return updatedProduct;
  }

  @Override
  @Transactional
  public void deleteProduct(UUID id) {
    var product = productReader.getProductByIdForUpdate(id);
    boolean hasOrganizationAssignments = productReader.hasOrganizationAssignments(id);
    validateProductCanBeDeleted(product, hasOrganizationAssignments, id);
    productWriter.deleteProduct(id);
  }
}
