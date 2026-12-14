package it.aruba.accountservice.mapper;

import it.aruba.accountservice.dto.ProductDTO;
import it.aruba.accountservice.entity.Product;
import it.aruba.accountservice.model.CreateProductRequest;
import it.aruba.accountservice.model.CreateProductResponse;
import it.aruba.accountservice.model.ProductCollectionResponse;
import it.aruba.accountservice.model.ProductListItem;
import it.aruba.accountservice.model.ProductResponse;
import it.aruba.accountservice.model.UpdateProductRequest;
import it.aruba.accountservice.model.UpdateProductResponse;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.data.domain.Page;

@Mapper(componentModel = "spring")
public interface ProductMapper {

  @Mapping(target = "status", ignore = true)
  @Mapping(target = "id", ignore = true)
  ProductDTO convertToDTO(CreateProductRequest createProductRequest);

  CreateProductResponse convertToResponse(ProductDTO createdProduct);

  ProductResponse convertToProductResponse(ProductDTO productDTO);

  UpdateProductResponse convertToUpdateResponse(ProductDTO productDTO);

  @Mapping(target = "status", ignore = true)
  ProductDTO convertToDTO(Product product);

  Product convertToEntity(ProductDTO productDTO);

  @Mapping(target = "id", source = "id")
  @Mapping(target = "name", source = "updateProductRequest.name")
  @Mapping(target = "description", source = "updateProductRequest.description")
  @Mapping(target = "status", ignore = true)
  ProductDTO convertToDTO(UUID id, UpdateProductRequest updateProductRequest);

  ProductListItem convertToProductListItem(ProductDTO productDTO);

  @Mapping(target = "totalPages", source = "totalPages")
  @Mapping(target = "totalElements", source = "totalElements")
  @Mapping(target = "size", source = "size")
  @Mapping(target = "page", source = "number")
  @Mapping(target = "items", source = "content")
  ProductCollectionResponse convertToCollectionResponse(Page<ProductDTO> products);
}
