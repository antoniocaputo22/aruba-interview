package it.aruba.accountservice.controller;

import it.aruba.accountservice.api.ProductsApi;
import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.mapper.ProductMapper;
import it.aruba.accountservice.model.*;
import it.aruba.accountservice.service.ProductService;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
public class ProductController implements ProductsApi {

  private final ProductMapper productMapper;
  private final ProductService productService;

  @Override
  public ResponseEntity<CreateProductResponse> createProduct(
      CreateProductRequest createProductRequest) {
    ProductDTO productToCreate = productMapper.convertToDTO(createProductRequest);
    ProductDTO createdProduct = productService.createProduct(productToCreate);
    CreateProductResponse response = productMapper.convertToResponse(createdProduct);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.getId())
            .toUri();
    return ResponseEntity.created(location).body(response);
  }

  @Override
  public ResponseEntity<ProductResponse> getProduct(UUID id) {
    ProductDTO product = productService.getProductById(id);
    ProductResponse response = productMapper.convertToProductResponse(product);
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<ProductCollectionResponse> listProducts(Integer page, Integer size) {
    Page<ProductDTO> products = productService.listProducts(page, size);
    ProductCollectionResponse response = productMapper.convertToCollectionResponse(products);
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<UpdateProductResponse> updateProduct(
      UUID id, UpdateProductRequest updateProductRequest) {
    ProductDTO productToUpdate = productMapper.convertToDTO(id, updateProductRequest);
    ProductDTO updatedProduct = productService.updateProduct(productToUpdate);
    UpdateProductResponse response = productMapper.convertToUpdateResponse(updatedProduct);
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<Void> deleteProduct(UUID id) {
    productService.deleteProduct(id);
    return ResponseEntity.noContent().build();
  }
}
