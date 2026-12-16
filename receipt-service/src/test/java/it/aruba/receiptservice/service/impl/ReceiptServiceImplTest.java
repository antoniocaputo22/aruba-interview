package it.aruba.receiptservice.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import it.aruba.receiptservice.client.AccountServiceClient;
import it.aruba.receiptservice.dto.*;
import it.aruba.receiptservice.entity.OperationType;
import it.aruba.receiptservice.entity.PaymentMethod;
import it.aruba.receiptservice.entity.ReceiptType;
import it.aruba.receiptservice.exception.ConflictValueException;
import it.aruba.receiptservice.exception.EligibilityException;
import it.aruba.receiptservice.exception.ReceiptNotFoundException;
import it.aruba.receiptservice.exception.ValidationRequestException;
import it.aruba.receiptservice.mapper.ReceiptMapper;
import it.aruba.receiptservice.reader.IdempotencyReader;
import it.aruba.receiptservice.reader.ReceiptReader;
import it.aruba.receiptservice.service.ReceiptPersistenceService;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class ReceiptServiceImplTest {
  private static final UUID ORG = UUID.randomUUID();
  private static final UUID ORIGINAL_ID = UUID.randomUUID();
  @Mock private IdempotencyReader idempotencyReader;
  @Mock private ReceiptReader receiptReader;
  @Mock private AccountServiceClient accountServiceClient;
  @Mock private ReceiptMapper receiptMapper;
  @Mock private ReceiptPersistenceService persistenceService;
  @InjectMocks private ReceiptServiceImpl service;

  @Test
  void issuesReceiptAndCalculatesRoundedLineAndDocumentAmounts() {
    ReceiptDTO request = request();
    ReceiptLineDTO line = line("2", "1.005", "22");
    request.setLines(List.of(line));
    when(idempotencyReader.findReceipt(ORG, OperationType.CREATE_RECEIPT, "key"))
        .thenReturn(Optional.empty());
    when(accountServiceClient.checkOrganizationProductEligibility(any(), any()))
        .thenReturn(new OrganizationAbilitationDTO(ORG, true, true));
    when(persistenceService.persist(request)).thenReturn(request);
    stubCalculatedLineAmounts();

    assertSame(request, service.issueReceipt(request));
    assertEquals(new BigDecimal("2.01"), line.getSubtotal());
    assertEquals(new BigDecimal("0.44"), line.getVatAmount());
    assertEquals(new BigDecimal("2.45"), line.getTotal());
    assertEquals(new BigDecimal("2.01"), request.getSubtotal());
    assertEquals(new BigDecimal("0.44"), request.getVatTotal());
    assertEquals(new BigDecimal("2.45"), request.getTotal());
    verify(persistenceService).persist(request);
  }

  @Test
  void allowsCalculatedAmountsCloseToDecimalMaximum() {
    ReceiptDTO request = request();
    ReceiptLineDTO line = line("96.153", "99999999.9999", "4");
    request.setLines(List.of(line));
    stubReceiptCreationPrerequisites();
    when(persistenceService.persist(request)).thenReturn(request);
    stubCalculatedLineAmounts();

    assertSame(request, service.issueReceipt(request));

    assertEquals(new BigDecimal("9615299999.99"), line.getSubtotal());
    assertEquals(new BigDecimal("384612000.00"), line.getVatAmount());
    assertEquals(new BigDecimal("9999911999.99"), line.getTotal());
    assertEquals(new BigDecimal("9999911999.99"), request.getTotal());
    verify(persistenceService).persist(request);
  }

  @Test
  void rejectsLineSubtotalAboveDecimalMaximumBeforePersistence() {
    ReceiptDTO request = request();
    request.setLines(List.of(line("101", "99999999.9999", "4")));
    stubReceiptCreationPrerequisites();

    ValidationRequestException exception =
        assertThrows(ValidationRequestException.class, () -> service.issueReceipt(request));

    assertTrue(exception.getDetail().contains("Receipt line subtotal"));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void rejectsLineTotalAboveDecimalMaximumWhenSubtotalFits() {
    ReceiptDTO request = request();
    request.setLines(List.of(line("100", "99999999.9999", "4")));
    stubReceiptCreationPrerequisites();

    ValidationRequestException exception =
        assertThrows(ValidationRequestException.class, () -> service.issueReceipt(request));

    assertTrue(exception.getDetail().contains("Receipt line total"));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void rejectsAggregateReceiptTotalAboveDecimalMaximumWhenLinesFit() {
    ReceiptDTO request = request();
    request.setLines(List.of(
        line("48.1", "99999999.9999", "4"),
        line("48.1", "99999999.9999", "4")));
    stubReceiptCreationPrerequisites();
    stubCalculatedLineAmounts();

    ValidationRequestException exception =
        assertThrows(ValidationRequestException.class, () -> service.issueReceipt(request));

    assertTrue(exception.getDetail().contains("Receipt total"));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void rejectsAggregateReceiptSubtotalAboveDecimalMaximumWhenLinesFit() {
    ReceiptDTO request = request();
    request.setLines(List.of(
        line("50", "99999999.9999", "4"),
        line("50", "99999999.9999", "4")));
    stubReceiptCreationPrerequisites();
    stubCalculatedLineAmounts();

    ValidationRequestException exception =
        assertThrows(ValidationRequestException.class, () -> service.issueReceipt(request));

    assertTrue(exception.getDetail().contains("Receipt subtotal"));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void rejectsDisabledOrganizationBeforePersistence() {
    ReceiptDTO request = request();
    when(idempotencyReader.findReceipt(any(), any(), any())).thenReturn(Optional.empty());
    when(accountServiceClient.checkOrganizationProductEligibility(any(), any()))
        .thenReturn(new OrganizationAbilitationDTO(ORG, false, false));
    assertThrows(EligibilityException.class, () -> service.issueReceipt(request));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void returnsExistingReceiptForSameIdempotentRequest() {
    ReceiptDTO request = request();
    ReceiptDTO existing = request();
    existing.getCreationIdempotencyRecord().setRequestHash(
        it.aruba.receiptservice.validator.IdempotencyValidator.calculateRequestHash(request));
    when(idempotencyReader.findReceipt(any(), eq(OperationType.CREATE_RECEIPT), eq("key")))
        .thenReturn(Optional.of(existing));
    assertSame(existing, service.issueReceipt(request));
    verifyNoInteractions(accountServiceClient, persistenceService);
  }

  @Test
  void rejectsReusedKeyWithDifferentRequest() {
    ReceiptDTO request = request();
    ReceiptDTO existing = request();
    existing.setCashRegisterId("different-register");
    existing.getCreationIdempotencyRecord().setRequestHash(
        it.aruba.receiptservice.validator.IdempotencyValidator.calculateRequestHash(existing));
    when(idempotencyReader.findReceipt(any(), eq(OperationType.CREATE_RECEIPT), eq("key")))
        .thenReturn(Optional.of(existing));
    assertThrows(ConflictValueException.class, () -> service.issueReceipt(request));
  }

  @Test
  void returnsWinnerWhenConcurrentCreateUsesSameIdempotencyKey() {
    ReceiptDTO request = request();
    ReceiptDTO winner = request();
    winner.getCreationIdempotencyRecord().setRequestHash(
        it.aruba.receiptservice.validator.IdempotencyValidator.calculateRequestHash(request));
    when(idempotencyReader.findReceipt(ORG, OperationType.CREATE_RECEIPT, "key"))
        .thenReturn(Optional.empty(), Optional.of(winner));
    when(accountServiceClient.checkOrganizationProductEligibility(any(), any()))
        .thenReturn(new OrganizationAbilitationDTO(ORG, true, true));
    when(persistenceService.persist(request))
        .thenThrow(new DataIntegrityViolationException("concurrent idempotency key"));

    assertSame(winner, service.issueReceipt(request));
  }

  @Test
  void failsClosedWhenAccountServiceFails() {
    ReceiptDTO request = request();
    when(idempotencyReader.findReceipt(any(), any(), any())).thenReturn(Optional.empty());
    when(accountServiceClient.checkOrganizationProductEligibility(any(), any()))
        .thenThrow(new IllegalStateException("unavailable"));
    assertThrows(IllegalStateException.class, () -> service.issueReceipt(request));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void retrievesReceiptOrReportsMissingIdentifier() {
    UUID id = UUID.randomUUID();
    ReceiptDTO receipt = request();
    when(receiptReader.findById(id)).thenReturn(Optional.of(receipt));
    assertSame(receipt, service.getReceiptById(id));
    when(receiptReader.findById(any())).thenReturn(Optional.empty());
    assertThrows(ReceiptNotFoundException.class, () -> service.getReceiptById(UUID.randomUUID()));
  }

  @Test
  void createsCancellationWhenOriginalHasNotBeenCancelled() {
    ReceiptDTO original = originalReceipt(ReceiptType.SALE);
    ReceiptDTO request = cancellationRequest();
    ReceiptDTO cancellation = ReceiptDTO.builder().receiptType(ReceiptType.CANCELLATION).build();
    ReceiptDTO saved = ReceiptDTO.builder().id(UUID.randomUUID()).build();
    stubOriginalReceipt(original);
    when(idempotencyReader.findReceipt(ORG, OperationType.CANCEL_RECEIPT, "cancel-key"))
        .thenReturn(Optional.empty());
    when(receiptReader.findCancellationByOriginalReceiptId(ORIGINAL_ID)).thenReturn(Optional.empty());
    when(receiptMapper.toCancellation(original, request)).thenReturn(cancellation);
    when(persistenceService.persistCancellation(cancellation)).thenReturn(saved);

    ReceiptDTO result = service.cancelReceipt(request);

    assertSame(saved, result);
    assertTrue(result.isCreated());
    verify(persistenceService).persistCancellation(cancellation);
  }

  @Test
  void returnsExistingCancellationForMatchingIdempotencyKey() {
    ReceiptDTO original = originalReceipt(ReceiptType.SALE);
    ReceiptDTO request = cancellationRequest();
    ReceiptDTO existingCancellation = ReceiptDTO.builder()
        .id(UUID.randomUUID())
        .cancellationIdempotencyRecord(IdempotencyRecordDTO.builder()
            .idempotencyKey("cancel-key")
            .requestHash(it.aruba.receiptservice.validator.IdempotencyValidator
                .calculateCancellationRequestHash(ORIGINAL_ID))
            .build())
        .build();
    stubOriginalReceipt(original);
    when(idempotencyReader.findReceipt(ORG, OperationType.CANCEL_RECEIPT, "cancel-key"))
        .thenReturn(Optional.of(existingCancellation));

    ReceiptDTO result = service.cancelReceipt(request);

    assertSame(existingCancellation, result);
    assertFalse(result.isCreated());
    verifyNoInteractions(persistenceService);
  }

  @Test
  void rejectsCancellationKeyReusedForDifferentReceipt() {
    ReceiptDTO original = originalReceipt(ReceiptType.SALE);
    ReceiptDTO request = cancellationRequest();
    ReceiptDTO existingCancellation = ReceiptDTO.builder()
        .cancellationIdempotencyRecord(
            IdempotencyRecordDTO.builder().requestHash("different-hash").build())
        .build();
    stubOriginalReceipt(original);
    when(idempotencyReader.findReceipt(ORG, OperationType.CANCEL_RECEIPT, "cancel-key"))
        .thenReturn(Optional.of(existingCancellation));

    assertThrows(ConflictValueException.class, () -> service.cancelReceipt(request));

    verifyNoInteractions(persistenceService);
  }

  @Test
  void refusesMissingOriginal() {
    ReceiptDTO request = cancellationRequest();
    when(receiptReader.findById(ORIGINAL_ID)).thenReturn(Optional.empty());

    assertThrows(ReceiptNotFoundException.class, () -> service.cancelReceipt(request));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void refusesCancellationOfAnotherCancellation() {
    ReceiptDTO request = cancellationRequest();
    when(receiptReader.findById(ORIGINAL_ID))
        .thenReturn(Optional.of(originalReceipt(ReceiptType.CANCELLATION)));

    assertThrows(ConflictValueException.class, () -> service.cancelReceipt(request));
    verifyNoInteractions(persistenceService);
  }

  @Test
  void returnsWinnerWhenConcurrentCancellationUsesSameIdempotencyKey() {
    ReceiptDTO original = originalReceipt(ReceiptType.SALE);
    ReceiptDTO request = cancellationRequest();
    ReceiptDTO cancellation = ReceiptDTO.builder().build();
    ReceiptDTO winner = ReceiptDTO.builder()
        .cancellationIdempotencyRecord(IdempotencyRecordDTO.builder()
            .requestHash(it.aruba.receiptservice.validator.IdempotencyValidator
                .calculateCancellationRequestHash(ORIGINAL_ID))
            .build())
        .build();
    stubOriginalReceipt(original);
    when(idempotencyReader.findReceipt(ORG, OperationType.CANCEL_RECEIPT, "cancel-key"))
        .thenReturn(Optional.empty(), Optional.of(winner));
    when(receiptReader.findCancellationByOriginalReceiptId(ORIGINAL_ID)).thenReturn(Optional.empty());
    when(receiptMapper.toCancellation(original, request)).thenReturn(cancellation);
    when(persistenceService.persistCancellation(cancellation))
        .thenThrow(new DataIntegrityViolationException("concurrent cancellation"));

    ReceiptDTO result = service.cancelReceipt(request);

    assertSame(winner, result);
    assertFalse(result.isCreated());
  }

  private void stubOriginalReceipt(ReceiptDTO original) {
    when(receiptReader.findById(ORIGINAL_ID)).thenReturn(Optional.of(original));
    doAnswer(invocation -> {
      ReceiptDTO request = invocation.getArgument(0);
      request.getCancellationIdempotencyRecord()
          .setOrganizationId(original.getOrganizationId());
      request.getCancellationIdempotencyRecord().setRequestHash(invocation.getArgument(2));
      return null;
    }).when(receiptMapper).updateCancelReceiptRequest(any(), any(), any());
  }

  private void stubReceiptCreationPrerequisites() {
    when(idempotencyReader.findReceipt(any(), any(), any())).thenReturn(Optional.empty());
    when(accountServiceClient.checkOrganizationProductEligibility(any(), any()))
        .thenReturn(new OrganizationAbilitationDTO(ORG, true, true));
  }

  private void stubCalculatedLineAmounts() {
    doAnswer(invocation -> {
      ReceiptLineDTO target = invocation.getArgument(0);
      target.setSubtotal(invocation.getArgument(1));
      target.setVatAmount(invocation.getArgument(2));
      target.setTotal(invocation.getArgument(3));
      return null;
    }).when(receiptMapper).valorizeCalculateValues(any(), any(), any(), any());
  }

  private static ReceiptDTO originalReceipt(ReceiptType type) {
    return ReceiptDTO.builder()
        .id(ORIGINAL_ID)
        .organizationId(ORG)
        .cashRegisterId("register")
        .receiptType(type)
        .paymentMethod(PaymentMethod.CARD)
        .subtotal(new BigDecimal("20.00"))
        .vatTotal(new BigDecimal("4.40"))
        .total(new BigDecimal("24.40"))
        .lines(new ArrayList<>())
        .build();
  }

  private static ReceiptDTO cancellationRequest() {
    return ReceiptDTO.builder()
        .id(ORIGINAL_ID)
        .cancellationIdempotencyRecord(
            IdempotencyRecordDTO.builder().idempotencyKey("cancel-key").build())
        .build();
  }

  private static ReceiptDTO request() {
    return ReceiptDTO.builder().organizationId(ORG).cashRegisterId("register")
        .creationIdempotencyRecord(IdempotencyRecordDTO.builder().idempotencyKey("key").build())
        .lines(new ArrayList<>()).build();
  }

  private static ReceiptLineDTO line(String quantity, String price, String vat) {
    return ReceiptLineDTO.builder().quantity(new BigDecimal(quantity))
        .unitPrice(new BigDecimal(price)).vatRate(new BigDecimal(vat)).build();
  }
}
