package it.aruba.receiptservice.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import it.aruba.receiptservice.client.AccountServiceClient;
import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.entity.PaymentMethod;
import it.aruba.receiptservice.entity.ReceiptType;
import it.aruba.receiptservice.service.ReceiptPersistenceService;
import it.aruba.receiptservice.writer.OutboxWriter;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("junit")
class ReceiptPersistenceServiceIntegrationTest {
  @Autowired ReceiptPersistenceService persistenceService;
  @Autowired JdbcTemplate jdbcTemplate;
  @MockitoBean AccountServiceClient accountServiceClient;
  @MockitoBean OutboxWriter outboxWriter;

  @Test
  void incrementsCounterAndUpdatesAuditTimestamps() {
    UUID organizationId = UUID.randomUUID();
    String cashRegisterId = "REG-AUDIT";
    UUID counterId = UUID.randomUUID();
    LocalDateTime initialCreatedAt = LocalDateTime.of(2026, 1, 1, 0, 0);
    LocalDateTime initialUpdatedAt = LocalDateTime.of(2026, 1, 1, 0, 0);
    jdbcTemplate.update(
        """
        INSERT INTO receipt_number_counter
          (id, organization_id, cash_register_id, last_number, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?)
        """,
        counterId.toString(),
        organizationId.toString(),
        cashRegisterId,
        41L,
        Timestamp.valueOf(initialCreatedAt),
        Timestamp.valueOf(initialUpdatedAt));

    persistenceService.persist(receipt(organizationId, cashRegisterId));

    assertThat(jdbcTemplate.queryForObject(
        "SELECT last_number FROM receipt_number_counter "
            + "WHERE organization_id = ? AND cash_register_id = ?",
        Long.class,
        organizationId.toString(),
        cashRegisterId)).isEqualTo(42L);

    Timestamp createdAt = jdbcTemplate.queryForObject(
        "SELECT created_at FROM receipt_number_counter "
            + "WHERE organization_id = ? AND cash_register_id = ?",
        Timestamp.class,
        organizationId.toString(),
        cashRegisterId);
    Timestamp updatedAt = jdbcTemplate.queryForObject(
        "SELECT updated_at FROM receipt_number_counter "
            + "WHERE organization_id = ? AND cash_register_id = ?",
        Timestamp.class,
        organizationId.toString(),
        cashRegisterId);

    assertThat(createdAt).isEqualTo(Timestamp.valueOf(initialCreatedAt));
    assertThat(updatedAt.toLocalDateTime()).isAfter(initialUpdatedAt);
  }

  @Test
  void rollsBackReceiptLinesAndIdempotencyWhenOutboxPersistenceFails() {
    UUID organizationId = UUID.randomUUID();
    String cashRegisterId = "REG-ROLLBACK";
    LocalDateTime initialCreatedAt = LocalDateTime.of(2026, 1, 1, 0, 0);
    LocalDateTime initialUpdatedAt = LocalDateTime.of(2026, 1, 1, 0, 0);
    jdbcTemplate.update(
        """
        INSERT INTO receipt_number_counter
          (id, organization_id, cash_register_id, last_number, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?)
        """,
        UUID.randomUUID().toString(),
        organizationId.toString(),
        cashRegisterId,
        41L,
        Timestamp.valueOf(initialCreatedAt),
        Timestamp.valueOf(initialUpdatedAt));
    doThrow(new IllegalStateException("outbox unavailable")).when(outboxWriter).save(any());

    assertThrows(
        IllegalStateException.class,
        () -> persistenceService.persist(receipt(organizationId, cashRegisterId)));

    assertThat(jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM receipt WHERE organization_id = ?",
        Integer.class,
        organizationId.toString())).isZero();
    assertThat(jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM receipt_line rl JOIN receipt r ON rl.receipt_id = r.id "
            + "WHERE r.organization_id = ?",
        Integer.class,
        organizationId.toString())).isZero();
    assertThat(jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM idempotency_record WHERE organization_id = ?",
        Integer.class,
        organizationId.toString())).isZero();
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_event", Integer.class))
        .isZero();
    assertThat(jdbcTemplate.queryForObject(
        "SELECT last_number FROM receipt_number_counter "
            + "WHERE organization_id = ? AND cash_register_id = ?",
        Long.class,
        organizationId.toString(),
        cashRegisterId)).isEqualTo(41L);
    assertThat(jdbcTemplate.queryForObject(
        "SELECT created_at FROM receipt_number_counter "
            + "WHERE organization_id = ? AND cash_register_id = ?",
        Timestamp.class,
        organizationId.toString(),
        cashRegisterId)).isEqualTo(Timestamp.valueOf(initialCreatedAt));
    assertThat(jdbcTemplate.queryForObject(
        "SELECT updated_at FROM receipt_number_counter "
            + "WHERE organization_id = ? AND cash_register_id = ?",
        Timestamp.class,
        organizationId.toString(),
        cashRegisterId)).isEqualTo(Timestamp.valueOf(initialUpdatedAt));
  }

  private static ReceiptDTO receipt(UUID organizationId, String cashRegisterId) {
    return ReceiptDTO.builder()
        .organizationId(organizationId)
        .cashRegisterId(cashRegisterId)
        .receiptType(ReceiptType.SALE)
        .paymentMethod(PaymentMethod.CARD)
        .subtotal(new BigDecimal("10.00"))
        .vatTotal(new BigDecimal("2.20"))
        .total(new BigDecimal("12.20"))
        .creationIdempotencyRecord(IdempotencyRecordDTO.builder()
            .organizationId(organizationId)
            .idempotencyKey(UUID.randomUUID().toString())
            .requestHash("a".repeat(64))
            .build())
        .lines(List.of(ReceiptLineDTO.builder()
            .description("Rollback line")
            .quantity(BigDecimal.ONE)
            .unitPrice(new BigDecimal("10.00"))
            .vatRate(new BigDecimal("22"))
            .subtotal(new BigDecimal("10.00"))
            .vatAmount(new BigDecimal("2.20"))
            .total(new BigDecimal("12.20"))
            .build()))
        .build();
  }
}
