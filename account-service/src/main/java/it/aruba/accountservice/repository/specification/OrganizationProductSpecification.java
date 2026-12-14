package it.aruba.accountservice.repository.specification;

import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.ProductStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

@NoArgsConstructor
public class OrganizationProductSpecification {
  public static Specification<OrganizationProduct> withFilters(
      UUID organizationId, ProductStatus status) {

    return (root, query, criteriaBuilder) -> {
      List<Predicate> predicates = new ArrayList<>();

      if (organizationId != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("organization").get("id"), organizationId));
      }
      if (status != null) {
        predicates.add(criteriaBuilder.equal(root.get("status"), status));
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }
}
