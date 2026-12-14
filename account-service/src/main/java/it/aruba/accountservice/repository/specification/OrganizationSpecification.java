package it.aruba.accountservice.repository.specification;

import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

@NoArgsConstructor
public class OrganizationSpecification {

  public static Specification<Organization> withFilters(
      OrganizationStatus status, String identifier) {

    return (root, query, criteriaBuilder) -> {
      List<Predicate> predicates = new ArrayList<>();

      if (status != null) {
        predicates.add(criteriaBuilder.equal(root.get("status"), status));
      }

      if (identifier != null && !identifier.isBlank()) {
        predicates.add(criteriaBuilder.equal(root.get("identifier"), identifier));
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }
}
