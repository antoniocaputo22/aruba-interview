package it.aruba.accountservice.service;

import it.aruba.accountservice.dto.ProductDTO;
import java.util.UUID;
import org.springframework.data.domain.Page;

public interface ProductService {
  ProductDTO createProduct(ProductDTO productDTO);

  ProductDTO getProductById(UUID id);

  Page<ProductDTO> listProducts(Integer page, Integer size);

  ProductDTO updateProduct(ProductDTO productDTO);

  void deleteProduct(UUID id);
}
