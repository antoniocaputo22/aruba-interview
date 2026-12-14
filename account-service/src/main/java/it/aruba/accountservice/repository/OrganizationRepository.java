package it.aruba.accountservice.repository;

import it.aruba.accountservice.entity.Organization;
import it.aruba.accountservice.entity.OrganizationStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface OrganizationRepository
    extends JpaRepository<Organization, UUID>, JpaSpecificationExecutor<Organization> {

  Optional<Organization> findByIdentifier(String identifier);

  Optional<Organization> findByLegalName(String legalName);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT o FROM Organization o WHERE o.id = :id")
  void findByIdForUpdate(UUID id);

  @Modifying
  @Query(
      "UPDATE Organization o SET o.status = :status, o.updatedAt = CURRENT_TIMESTAMP "
          + "WHERE o.id = :id")
  void updateStatusById(UUID id, OrganizationStatus status);
}
