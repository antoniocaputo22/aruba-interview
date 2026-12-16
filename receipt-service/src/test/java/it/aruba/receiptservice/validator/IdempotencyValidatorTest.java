package it.aruba.receiptservice.validator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.entity.PaymentMethod;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IdempotencyValidatorTest {
  private static final UUID ORGANIZATION_ID =
      UUID.fromString("f04f0040-5782-4c79-8b64-52406c1a8b2b");

  @Test
  void requestHashIgnoresDecimalScaleButChangesWithRequestContent() {
    ReceiptDTO first = request("2", "10.0", "Service");
    ReceiptDTO sameAmountsWithDifferentScale = request("2.000", "10.00", "Service");
    ReceiptDTO differentDescription = request("2.000", "10.00", "Different service");

    assertEquals(
        IdempotencyValidator.calculateRequestHash(first),
        IdempotencyValidator.calculateRequestHash(sameAmountsWithDifferentScale));
    assertNotEquals(
        IdempotencyValidator.calculateRequestHash(first),
        IdempotencyValidator.calculateRequestHash(differentDescription));
  }

  @Test
  void cancellationRequestHashIsStableForReceiptIdAndDistinctAcrossReceipts() {
    UUID receiptId = UUID.randomUUID();

    assertEquals(
        IdempotencyValidator.calculateCancellationRequestHash(receiptId),
        IdempotencyValidator.calculateCancellationRequestHash(receiptId));
    assertNotEquals(
        IdempotencyValidator.calculateCancellationRequestHash(receiptId),
        IdempotencyValidator.calculateCancellationRequestHash(UUID.randomUUID()));
  }

  private static ReceiptDTO request(String quantity, String unitPrice, String description) {
    return ReceiptDTO.builder()
        .organizationId(ORGANIZATION_ID)
        .cashRegisterId("register")
        .customerName("customer")
        .paymentMethod(PaymentMethod.CARD)
        .lines(List.of(
            ReceiptLineDTO.builder()
                .description(description)
                .quantity(new BigDecimal(quantity))
                .unitPrice(new BigDecimal(unitPrice))
                .vatRate(new BigDecimal("22"))
                .build()))
        .build();
  }
}
