package it.aruba.accountservice.handler;

import it.aruba.accountservice.exception.ConflictValueException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.exception.EntityNotFoundException;
import it.aruba.accountservice.exception.ValidationRequestException;
import it.aruba.accountservice.mapper.ProblemDetailMapper;
import it.aruba.accountservice.model.ProblemDetails;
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

  @ExceptionHandler(EntityAlreadyExistException.class)
  public ResponseEntity<ProblemDetails> handleEntityAlreadyExistException(
      EntityAlreadyExistException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error(
        "EntityAlreadyExistException: Entity {} already exists with id {} - TraceId: {}",
        e.getEntity().getEntityName(),
        e.getEntityId(),
        traceId);
    String detail =
        String.format(
            "The entity %s with id %s already exists.",
            e.getEntity().getEntityName(), e.getEntityId());
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "Entity Already Exists",
            detail,
            HttpStatus.CONFLICT.value(),
            "https://example.com/entity-already-exists",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.CONFLICT).body(problemDetails);
  }

  @ExceptionHandler(EntityNotFoundException.class)
  public ResponseEntity<ProblemDetails> handleEntityNotFoundException(
      EntityNotFoundException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error(
        "EntityNotFoundException: Entity {} not found with identifier {} - TraceId: {}",
        e.getEntity().getEntityName(),
        e.getRequestId(),
        traceId);
    String detail =
        String.format(
            "The entity %s with identifier %s was not found.",
            e.getEntity().getEntityName(), e.getRequestId());
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "Entity Not Found",
            detail,
            HttpStatus.NOT_FOUND.value(),
            "https://example.com/entity-not-found",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problemDetails);
  }

  @ExceptionHandler(ValidationRequestException.class)
  public ResponseEntity<ProblemDetails> handleValidationRequestException(
      ValidationRequestException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error("ValidationRequestException: {} - TraceId: {}", e.getDetail(), traceId);
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "Request not valid",
            e.getDetail(),
            HttpStatus.BAD_REQUEST.value(),
            "https://example.com/request-not-valid",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problemDetails);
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

  private static String getTraceId() {
    return MDC.get("traceId") != null ? MDC.get("traceId") : "no-trace";
  }
}
