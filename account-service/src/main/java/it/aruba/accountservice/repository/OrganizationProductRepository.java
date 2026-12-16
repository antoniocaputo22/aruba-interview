package it.aruba.accountservice.repository;

import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.ProductStatus;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface OrganizationProductRepository
    extends JpaRepository<OrganizationProduct, UUID>,
        JpaSpecificationExecutor<OrganizationProduct> {

  boolean existsByProductId(UUID productId);

  Optional<OrganizationProduct> findByOrganizationIdAndProductId(
      UUID organizationId, UUID productId);

  boolean existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
      UUID organizationId,
      String productName,
      ProductStatus status,
      LocalDate startDate,
      LocalDate endDate);

  boolean existsByOrganizationIdAndProduct_NameAndStatusAndStartDateLessThanEqualAndEndDateIsNull(
      UUID organizationId, String productName, ProductStatus status, LocalDate startDate);

  boolean existsByOrganizationIdAndProductIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
      UUID organizationId, UUID productId, ProductStatus status, LocalDate startDate, LocalDate endDate);

  boolean existsByOrganizationIdAndProductIdAndStatusAndStartDateLessThanEqualAndEndDateIsNull(
      UUID organizationId, UUID productId, ProductStatus status, LocalDate startDate);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
      """
      UPDATE OrganizationProduct o
         SET o.status = :status,
             o.updatedAt = CURRENT_TIMESTAMP,
             o.startDate = COALESCE(:startDate, o.startDate),
             o.endDate = COALESCE(:endDate, o.endDate)
       WHERE o.id = :id
      """)
  void updateStatusById(UUID id, ProductStatus status, LocalDate startDate, LocalDate endDate);
}
