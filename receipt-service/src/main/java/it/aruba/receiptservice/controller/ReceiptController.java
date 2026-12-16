package it.aruba.receiptservice.controller;

import it.aruba.receiptservice.api.ReceiptsApi;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.mapper.ReceiptMapper;
import it.aruba.receiptservice.model.CreateReceiptRequest;
import it.aruba.receiptservice.model.ReceiptResponse;
import it.aruba.receiptservice.service.ReceiptService;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
public class ReceiptController implements ReceiptsApi {

  private final ReceiptMapper receiptMapper;
  private final ReceiptService receiptService;

  @Override
  public ResponseEntity<ReceiptResponse> cancelReceipt(UUID id, String idempotencyKey) {
    ReceiptDTO receiptToCancel = receiptMapper.convertToDTO(id, idempotencyKey);
    ReceiptDTO canceledReceipt = receiptService.cancelReceipt(receiptToCancel);
    ReceiptResponse response = receiptMapper.convertToResponse(canceledReceipt);
    if (!canceledReceipt.isCreated()) {
      return ResponseEntity.ok(response);
    }

    URI location =
        ServletUriComponentsBuilder.fromCurrentContextPath()
            .path("/api/v1/receipts/{id}")
            .buildAndExpand(response.getId())
            .toUri();
    return ResponseEntity.created(location).body(response);
  }

  @Override
  public ResponseEntity<ReceiptResponse> getReceipt(UUID id) {
    ReceiptDTO receipt = receiptService.getReceiptById(id);
    ReceiptResponse response = receiptMapper.convertToResponse(receipt);
    return ResponseEntity.ok(response);
  }

  @Override
  public ResponseEntity<ReceiptResponse> issueReceipt(
      String idempotencyKey, CreateReceiptRequest createReceiptRequest) {
    ReceiptDTO newReceipt = receiptMapper.convertToDTO(createReceiptRequest, idempotencyKey);
    ReceiptDTO createdReceipt = receiptService.issueReceipt(newReceipt);
    ReceiptResponse response = receiptMapper.convertToResponse(createdReceipt);
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.getId())
            .toUri();
    return ResponseEntity.created(location).body(response);
  }
}
