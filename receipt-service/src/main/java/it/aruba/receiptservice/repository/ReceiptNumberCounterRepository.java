package it.aruba.receiptservice.repository;

import it.aruba.receiptservice.entity.ReceiptNumberCounter;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ReceiptNumberCounterRepository extends JpaRepository<ReceiptNumberCounter, UUID> {

  @Modifying
  @Query(
      value =
          """
          INSERT INTO receipt_number_counter
            (id, organization_id, cash_register_id, last_number, created_at, updated_at)
          VALUES
            (:id, :organizationId, :cashRegisterId, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6))
          ON DUPLICATE KEY UPDATE id = id
          """,
      nativeQuery = true)
  int initializeIfAbsent(
      @Param("id") String id,
      @Param("organizationId") String organizationId,
      @Param("cashRegisterId") String cashRegisterId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query(
      """
      SELECT c
      FROM ReceiptNumberCounter c
      WHERE c.organizationId = :organizationId
        AND c.cashRegisterId = :cashRegisterId
      """)
  Optional<ReceiptNumberCounter> findByOrganizationAndCashRegisterForUpdate(
      UUID organizationId, String cashRegisterId);

  @Modifying
  @Query(
      """
      UPDATE ReceiptNumberCounter c
      SET c.lastNumber = :number,
          c.updatedAt = CURRENT_TIMESTAMP
      WHERE c.id = :id
      """)
  int updateLastNumber(@Param("id") UUID id, @Param("number") Long number);
}
