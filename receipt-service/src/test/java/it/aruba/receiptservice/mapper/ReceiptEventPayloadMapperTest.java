package it.aruba.receiptservice.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptEventPayloadDTO;
import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.entity.PaymentMethod;
import it.aruba.receiptservice.entity.ReceiptType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ReceiptEventPayloadMapperTest {
  private static final ObjectMapper OBJECT_MAPPER =
      new ObjectMapper()
          .registerModule(new JavaTimeModule())
          .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
  private static final ReceiptEventPayloadMapper PAYLOAD_MAPPER =
      Mappers.getMapper(ReceiptEventPayloadMapper.class);
  private static final OutboxEventMapper OUTBOX_EVENT_MAPPER =
      Mappers.getMapper(OutboxEventMapper.class);

  @Test
  void mapsBusinessDataForIssuanceAndCancellationWithoutInternalFields() {
    UUID originalReceiptId = UUID.randomUUID();
    ReceiptDTO issuedReceipt = receipt(ReceiptType.SALE, null);
    ReceiptDTO cancelledReceipt =
        receipt(ReceiptType.CANCELLATION, originalReceiptId);

    JsonNode serializedReceipt = OBJECT_MAPPER.valueToTree(issuedReceipt);
    assertThat(serializedReceipt.path("creationIdempotencyRecord")
            .path("idempotencyKey").asText())
        .isEqualTo("creation-key-secret");
    assertThat(serializedReceipt.path("cancellationIdempotencyRecord")
            .path("requestHash").asText())
        .isEqualTo("cancellation-hash-secret");

    ReceiptEventPayloadDTO issuedPayload = PAYLOAD_MAPPER.toEventPayload(issuedReceipt);
    ReceiptEventPayloadDTO cancelledPayload = PAYLOAD_MAPPER.toEventPayload(cancelledReceipt);
    JsonNode issuedEvent =
        OUTBOX_EVENT_MAPPER.convertToDTO(issuedPayload, OBJECT_MAPPER).getPayload();
    JsonNode cancelledEvent =
        OUTBOX_EVENT_MAPPER.convertCancelledToDTO(cancelledPayload, OBJECT_MAPPER).getPayload();

    assertThat(OUTBOX_EVENT_MAPPER.convertToDTO(issuedPayload, OBJECT_MAPPER).getEventType())
        .isEqualTo("RECEIPT_ISSUED");
    assertBusinessPayload(issuedEvent, issuedReceipt);
    assertThat(OUTBOX_EVENT_MAPPER
            .convertCancelledToDTO(cancelledPayload, OBJECT_MAPPER)
            .getEventType())
        .isEqualTo("RECEIPT_CANCELLED");
    assertBusinessPayload(cancelledEvent, cancelledReceipt);
    assertThat(cancelledEvent.get("originalReceiptId").asText())
        .isEqualTo(originalReceiptId.toString());
  }

  private static void assertBusinessPayload(JsonNode payload, ReceiptDTO receipt) {
    assertThat(payload.get("id").asText()).isEqualTo(receipt.getId().toString());
    assertThat(payload.get("organizationId").asText())
        .isEqualTo(receipt.getOrganizationId().toString());
    assertThat(payload.get("cashRegisterId").asText()).isEqualTo("REGISTER-1");
    assertThat(payload.get("receiptNumber").asLong()).isEqualTo(42L);
    assertThat(payload.get("receiptType").asText()).isEqualTo(receipt.getReceiptType().name());
    assertThat(payload.get("paymentMethod").asText()).isEqualTo("CARD");
    assertThat(payload.get("customerName").asText()).isEqualTo("Event customer");
    assertThat(payload.get("subtotal").decimalValue()).isEqualByComparingTo("10.00");
    assertThat(payload.get("vatTotal").decimalValue()).isEqualByComparingTo("2.20");
    assertThat(payload.get("total").decimalValue()).isEqualByComparingTo("12.20");
    assertThat(payload.get("issuedAt").asText()).isEqualTo("2026-01-02T03:04:05");
    assertThat(payload.get("createdAt").asText()).isEqualTo("2026-01-02T03:03:05");
    assertThat(payload.at("/lines/0/description").asText()).isEqualTo("Consulting");
    assertThat(payload.at("/lines/0/quantity").decimalValue()).isEqualByComparingTo("2");
    assertThat(payload.at("/lines/0/unitPrice").decimalValue()).isEqualByComparingTo("5.00");
    assertThat(payload.at("/lines/0/vatRate").decimalValue()).isEqualByComparingTo("22");
    assertThat(payload.at("/lines/0/subtotal").decimalValue()).isEqualByComparingTo("10.00");
    assertThat(payload.at("/lines/0/vatAmount").decimalValue()).isEqualByComparingTo("2.20");
    assertThat(payload.at("/lines/0/total").decimalValue()).isEqualByComparingTo("12.20");
    assertThat(payload.has("creationIdempotencyRecord")).isFalse();
    assertThat(payload.has("cancellationIdempotencyRecord")).isFalse();
    assertThat(payload.has("idempotencyKey")).isFalse();
    assertThat(payload.has("requestHash")).isFalse();
    assertThat(payload.at("/lines/0/id").isMissingNode()).isTrue();
    assertThat(payload.at("/lines/0/createdAt").isMissingNode()).isTrue();
    assertThat(payload.toString())
        .doesNotContain("creation-key-secret", "cancellation-key-secret")
        .doesNotContain("creation-hash-secret", "cancellation-hash-secret");
  }

  private static ReceiptDTO receipt(ReceiptType receiptType, UUID originalReceiptId) {
    return ReceiptDTO.builder()
        .id(UUID.randomUUID())
        .organizationId(UUID.randomUUID())
        .cashRegisterId("REGISTER-1")
        .receiptNumber(42L)
        .receiptType(receiptType)
        .paymentMethod(PaymentMethod.CARD)
        .customerName("Event customer")
        .originalReceiptId(originalReceiptId)
        .subtotal(new BigDecimal("10.00"))
        .vatTotal(new BigDecimal("2.20"))
        .total(new BigDecimal("12.20"))
        .issuedAt(LocalDateTime.parse("2026-01-02T03:04:05"))
        .createdAt(LocalDateTime.parse("2026-01-02T03:03:05"))
        .creationIdempotencyRecord(
            IdempotencyRecordDTO.builder()
                .idempotencyKey("creation-key-secret")
                .requestHash("creation-hash-secret")
                .build())
        .cancellationIdempotencyRecord(
            IdempotencyRecordDTO.builder()
                .idempotencyKey("cancellation-key-secret")
                .requestHash("cancellation-hash-secret")
                .build())
        .lines(
            List.of(
                ReceiptLineDTO.builder()
                    .id(UUID.randomUUID())
                    .description("Consulting")
                    .quantity(new BigDecimal("2"))
                    .unitPrice(new BigDecimal("5.00"))
                    .vatRate(new BigDecimal("22"))
                    .subtotal(new BigDecimal("10.00"))
                    .vatAmount(new BigDecimal("2.20"))
                    .total(new BigDecimal("12.20"))
                    .createdAt(LocalDateTime.parse("2026-01-02T03:03:30"))
                    .build()))
        .build();
  }
}
