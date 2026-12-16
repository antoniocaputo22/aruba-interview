package it.aruba.receiptservice.service.impl;

import static it.aruba.receiptservice.validator.IdempotencyValidator.calculateCancellationRequestHash;
import static it.aruba.receiptservice.validator.IdempotencyValidator.calculateRequestHash;
import static it.aruba.receiptservice.validator.IdempotencyValidator.validateIdempotencyHash;
import static it.aruba.receiptservice.validator.ReceiptValidator.*;

import it.aruba.receiptservice.client.AccountServiceClient;
import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.dto.OrganizationAbilitationDTO;
import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.entity.OperationType;
import it.aruba.receiptservice.exception.ReceiptNotFoundException;
import it.aruba.receiptservice.mapper.ReceiptMapper;
import it.aruba.receiptservice.reader.IdempotencyReader;
import it.aruba.receiptservice.reader.ReceiptReader;
import it.aruba.receiptservice.service.ReceiptPersistenceService;
import it.aruba.receiptservice.service.ReceiptService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReceiptServiceImpl implements ReceiptService {
  private static final String PRODUCT_NAME = "SCONTRINA";
  private final IdempotencyReader idempotencyReader;
  private final ReceiptReader receiptReader;
  private final AccountServiceClient accountServiceClient;
  private final ReceiptMapper receiptMapper;
  private final ReceiptPersistenceService persistenceService;

  @Override
  public ReceiptDTO issueReceipt(ReceiptDTO receipt) {
    receipt.getCreationIdempotencyRecord().setRequestHash(calculateRequestHash(receipt));
    Optional<ReceiptDTO> existing = findByIdempotency(receipt);
    if (existing.isPresent()) return existing.get();

    OrganizationAbilitationDTO eligibility =
        accountServiceClient.checkOrganizationProductEligibility(
            receipt.getOrganizationId(), PRODUCT_NAME);
    validateOrganizationAbilitation(eligibility);
    calculateTotals(receipt);
    return createReceiptWithManagedIdempotency(receipt);
  }

  private Optional<ReceiptDTO> findByIdempotency(ReceiptDTO receipt) {
    var record = receipt.getCreationIdempotencyRecord();
    Optional<ReceiptDTO> found =
        idempotencyReader.findReceipt(
            receipt.getOrganizationId(), OperationType.CREATE_RECEIPT, record.getIdempotencyKey());
    found.ifPresent(value -> {
      log.info("Found receipt by idempotencyKey {} on issue receipt", record.getIdempotencyKey());
      validateIdempotencyHash(record, value.getCreationIdempotencyRecord().getRequestHash());
    });
    return found;
  }

  private void calculateTotals(ReceiptDTO receipt) {
    receipt.getLines().forEach(this::calculateLine);
    receipt.setSubtotal(
        receipt.getLines().stream()
            .map(ReceiptLineDTO::getSubtotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add));
    receipt.setVatTotal(
        receipt.getLines().stream()
            .map(ReceiptLineDTO::getVatAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add));
    receipt.setTotal(
        receipt.getLines().stream()
            .map(ReceiptLineDTO::getTotal)
            .reduce(BigDecimal.ZERO, BigDecimal::add));
    validateMonetaryAmount(receipt.getSubtotal(), "Receipt subtotal");
    validateMonetaryAmount(receipt.getVatTotal(), "Receipt VAT total");
    validateMonetaryAmount(receipt.getTotal(), "Receipt total");
  }

  private void calculateLine(ReceiptLineDTO line) {
    BigDecimal subtotal =
        line.getQuantity().multiply(line.getUnitPrice()).setScale(2, RoundingMode.HALF_UP);
    BigDecimal vatAmount =
        subtotal.multiply(line.getVatRate()).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    BigDecimal total = subtotal.add(vatAmount).setScale(2, RoundingMode.HALF_UP);
    validateMonetaryAmount(subtotal, "Receipt line subtotal");
    validateMonetaryAmount(vatAmount, "Receipt line VAT amount");
    validateMonetaryAmount(total, "Receipt line total");
    receiptMapper.valorizeCalculateValues(line, subtotal, vatAmount, total);
  }

  private ReceiptDTO createReceiptWithManagedIdempotency(ReceiptDTO receipt) {
    try {
      return persistenceService.persist(receipt);
    } catch (DataIntegrityViolationException exception) {
      Optional<ReceiptDTO> winner = findByIdempotency(receipt);
      if (winner.isEmpty()) throw exception;
      validateIdempotencyHash(
          receipt.getCreationIdempotencyRecord(),
          winner.get().getCreationIdempotencyRecord().getRequestHash());
      return winner.get();
    }
  }

  @Override
  public ReceiptDTO cancelReceipt(ReceiptDTO receiptToCancel) {
    ReceiptDTO original = retrieveValidOriginalReceipt(receiptToCancel);
    String requestHash = calculateCancellationRequestHash(original.getId());
    receiptMapper.updateCancelReceiptRequest(receiptToCancel, original, requestHash);
    Optional<ReceiptDTO> existingByKey =
        getValidReceiptExistingByKey(original, receiptToCancel.getCancellationIdempotencyRecord());
    if (existingByKey.isPresent()) {
      return markCancellationCreated(existingByKey.get(), false);
    }

    Optional<ReceiptDTO> cancellation =
        receiptReader.findCancellationByOriginalReceiptId(original.getId());
    if (cancellation.isPresent()) {
      return markCancellationCreated(
          persistCancellationKey(cancellation.get(), receiptToCancel), false);
    }

    ReceiptDTO document = receiptMapper.toCancellation(original, receiptToCancel);
    return persistCancellation(
        receiptToCancel, document, original, receiptToCancel.getCancellationIdempotencyRecord());
  }

  private ReceiptDTO persistCancellation(
      ReceiptDTO receiptToCancel,
      ReceiptDTO document,
      ReceiptDTO original,
      IdempotencyRecordDTO cancellationIdempotencyRecord) {
    try {
      return markCancellationCreated(persistenceService.persistCancellation(document), true);
    } catch (DataIntegrityViolationException exception) {
      Optional<ReceiptDTO> winnerByKey =
          getValidReceiptExistingByKey(original, cancellationIdempotencyRecord);
      if (winnerByKey.isPresent()) {
        return markCancellationCreated(winnerByKey.get(), false);
      }
      Optional<ReceiptDTO> winner =
          receiptReader.findCancellationByOriginalReceiptId(original.getId());
      if (winner.isEmpty()) throw exception;
      return markCancellationCreated(persistCancellationKey(winner.get(), receiptToCancel), false);
    }
  }

  private ReceiptDTO markCancellationCreated(ReceiptDTO cancellation, boolean created) {
    cancellation.setCreated(created);
    return cancellation;
  }

  private Optional<ReceiptDTO> getValidReceiptExistingByKey(
      ReceiptDTO original, IdempotencyRecordDTO cancellationIdempotencyRecord) {
    Optional<ReceiptDTO> existingByKey =
        idempotencyReader.findReceipt(
            original.getOrganizationId(),
            OperationType.CANCEL_RECEIPT,
            cancellationIdempotencyRecord.getIdempotencyKey());
    existingByKey.ifPresent(receiptDTO ->
        validateIdempotencyHash(
            cancellationIdempotencyRecord,
            receiptDTO.getCancellationIdempotencyRecord().getRequestHash()));
    return existingByKey;
  }

  private @NonNull ReceiptDTO retrieveValidOriginalReceipt(ReceiptDTO receiptToCancel) {
    Optional<ReceiptDTO> optionalOriginal = receiptReader.findById(receiptToCancel.getId());
    validateReceiptExists(optionalOriginal.isPresent(), receiptToCancel.getId());
    ReceiptDTO original = optionalOriginal.get();
    validateReceiptIsNotCancellation(original);
    return original;
  }

  private ReceiptDTO persistCancellationKey(ReceiptDTO cancellation, ReceiptDTO keyRequest) {
    Optional<ReceiptDTO> existing =
        getValidReceiptExistingByKey(keyRequest, keyRequest.getCancellationIdempotencyRecord());
    return existing.orElseGet(() -> persistCancellationIdempotency(cancellation, keyRequest));
  }

  private ReceiptDTO persistCancellationIdempotency(
      ReceiptDTO cancellation, ReceiptDTO keyRequest) {
    try {
      return persistenceService.persistCancellationIdempotency(cancellation, keyRequest);
    } catch (DataIntegrityViolationException exception) {
      Optional<ReceiptDTO> winner =
          getValidReceiptExistingByKey(cancellation, keyRequest.getCancellationIdempotencyRecord());
      if (winner.isEmpty()) throw exception;
      return winner.get();
    }
  }

  @Override
  public ReceiptDTO getReceiptById(UUID id) {
    return receiptReader.findById(id).orElseThrow(() -> new ReceiptNotFoundException(id));
  }
}
