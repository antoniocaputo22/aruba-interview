package it.aruba.receiptservice.handler;

import it.aruba.receiptservice.exception.ConflictValueException;
import it.aruba.receiptservice.exception.EligibilityException;
import it.aruba.receiptservice.exception.ReceiptNotFoundException;
import it.aruba.receiptservice.mapper.ProblemDetailMapper;
import it.aruba.receiptservice.model.ProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@Slf4j
public class ManagedExceptionHandler {

  private final ProblemDetailMapper problemDetailMapper;

  @ExceptionHandler(ReceiptNotFoundException.class)
  public ResponseEntity<ProblemDetails> handleReceiptNotFoundException(
      ReceiptNotFoundException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error("Receipt with id {} not found - TraceId: {}", e.getReceiptId(), traceId);
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "Receipt Not Found",
            e.getMessage(),
            HttpStatus.NOT_FOUND.value(),
            "https://example.com/receipt-not-found",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problemDetails);
  }

  @ExceptionHandler(ConflictValueException.class)
  public ResponseEntity<ProblemDetails> handleConflictValueException(
      ConflictValueException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error(
        "ConflictValueException: {} - EntityId: {} - TraceId: {}",
        e.getDetail(),
        e.getEntityId(),
        traceId);
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "Conflict value",
            e.getDetail(),
            HttpStatus.CONFLICT.value(),
            "https://example.com/conflict-value",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.CONFLICT).body(problemDetails);
  }

  @ExceptionHandler(EligibilityException.class)
  public ResponseEntity<ProblemDetails> handleEligibilityException(
      EligibilityException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error(
        "EligibilityException: {} - EntityId: {} - TraceId: {}",
        e.getDetail(),
        e.getEntityId(),
        traceId);
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "Entity not enabled",
            e.getDetail(),
            HttpStatus.FORBIDDEN.value(),
            "https://example.com/entity-not-enabled",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problemDetails);
  }

  private static String getTraceId() {
    return MDC.get("traceId") != null ? MDC.get("traceId") : "no-trace";
  }
}
