package it.aruba.accountservice.reader;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.mapper.ProductMapper;
import it.aruba.accountservice.repository.ProductRepository;
import it.aruba.accountservice.repository.OrganizationProductRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProductReader {

  private final ProductRepository productRepository;
  private final OrganizationProductRepository organizationProductRepository;
  private final ProductMapper productMapper;

  public Optional<ProductDTO> getProductByName(String name) {
    return productRepository.findByName(name).map(productMapper::convertToDTO);
  }

  public Optional<ProductDTO> getProductById(UUID id) {
    return productRepository.findById(id).map(productMapper::convertToDTO);
  }

  public Optional<ProductDTO> getProductByIdForUpdate(UUID id) {
    return productRepository.findByIdForUpdate(id).map(productMapper::convertToDTO);
  }

  public boolean hasOrganizationAssignments(UUID productId) {
    return organizationProductRepository.existsByProductId(productId);
  }

  public Page<ProductDTO> listProducts(Integer page, Integer size) {
    Pageable pageable = Pageable.ofSize(size).withPage(page);
    Page<Product> products = productRepository.findAll(pageable);
    return products.map(productMapper::convertToDTO);
  }
}
