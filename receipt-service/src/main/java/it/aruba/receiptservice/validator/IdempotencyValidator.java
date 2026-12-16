package it.aruba.receiptservice.validator;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.exception.ConflictValueException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class IdempotencyValidator {

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  public static void validateIdempotencyHash(
      IdempotencyRecordDTO recordToValidate, String expectedHash) {
    String hashToValidate = recordToValidate.getRequestHash();
    if (!expectedHash.equals(hashToValidate)) {
      throw new ConflictValueException(
          recordToValidate.getId(), "Hash value not equals as expected");
    }
  }

  public static String calculateRequestHash(ReceiptDTO receipt) {
    ObjectNode request = OBJECT_MAPPER.createObjectNode();
    request.put("organizationId", receipt.getOrganizationId().toString());
    request.put("cashRegisterId", receipt.getCashRegisterId());
    request.put("customerName", receipt.getCustomerName());
    request.put(
        "paymentMethod",
        receipt.getPaymentMethod() == null ? null : receipt.getPaymentMethod().name());
    ArrayNode lines = request.putArray("lines");
    for (ReceiptLineDTO line : receipt.getLines()) {
      ObjectNode requestLine = lines.addObject();
      requestLine.put("description", line.getDescription());
      requestLine.put("quantity", line.getQuantity().stripTrailingZeros());
      requestLine.put("unitPrice", line.getUnitPrice().stripTrailingZeros());
      requestLine.put("vatRate", line.getVatRate().stripTrailingZeros());
    }

    try {
      byte[] requestBytes = OBJECT_MAPPER.writeValueAsBytes(request);
      byte[] hash = MessageDigest.getInstance("SHA-256").digest(requestBytes);
      return HexFormat.of().formatHex(hash);
    } catch (JsonProcessingException | NoSuchAlgorithmException exception) {
      throw new IllegalStateException("Unable to calculate receipt request hash", exception);
    }
  }

  public static String calculateCancellationRequestHash(UUID receiptId) {
    try {
      byte[] hash = MessageDigest.getInstance("SHA-256").digest(receiptId.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("Unable to calculate cancellation request hash", exception);
    }
  }
}
