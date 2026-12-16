package it.aruba.receiptservice.repository;

import it.aruba.receiptservice.entity.IdempotencyRecord;
import it.aruba.receiptservice.entity.OperationType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, UUID> {

  Optional<IdempotencyRecord> findByOrganizationIdAndOperationTypeAndIdempotencyKey(
      UUID organizationId, OperationType operationType, String idempotencyKey);
}
