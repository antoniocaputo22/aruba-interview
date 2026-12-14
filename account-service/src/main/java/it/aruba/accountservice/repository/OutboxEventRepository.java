package it.aruba.accountservice.repository;

import it.aruba.accountservice.entity.AggregateType;
import it.aruba.accountservice.entity.OutboxEvent;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

  @Query(
      """
      SELECT COALESCE(MAX(e.aggregateVersion), 0)
      FROM OutboxEvent e
      WHERE e.aggregateId = :aggregateId
        AND e.aggregateType = :aggregateType
      """)
  int findLastAggregateVersion(UUID aggregateId, AggregateType aggregateType);

  @Query(
      """
      SELECT o FROM OutboxEvent o
      WHERE o.publishedAt IS NULL
        AND o.nextAttemptAt <= CURRENT_TIMESTAMP
        AND o.attempts < :maxAttempts
      ORDER BY o.occurredAt ASC
      """)
  List<OutboxEvent> findPendingEvents(Integer maxAttempts, Pageable pageable);

  @Modifying
  @Query(
      """
      UPDATE OutboxEvent o SET o.publishedAt = CURRENT_TIMESTAMP, o.lastError = null WHERE id = :id
      """)
  void markPublishedById(UUID id);

  @Modifying
  @Query(
      """
      UPDATE OutboxEvent o SET
             o.lastError = :errorMessage,
             o.attempts = :attempts,
             o.nextAttemptAt = :nextAttemptAt
      WHERE id = :id
      """)
  void markFailedById(UUID id, Integer attempts, String errorMessage, LocalDateTime nextAttemptAt);
}
