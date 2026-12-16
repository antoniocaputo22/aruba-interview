package it.aruba.receiptservice.handler;

import it.aruba.receiptservice.exception.ExternalServiceException;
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
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@Slf4j
public class ExternalServiceExceptionHandler {
  private final ProblemDetailMapper problemDetailMapper;

  @ExceptionHandler(ExternalServiceException.class)
  public ResponseEntity<ProblemDetails> handleExternalServiceException(
      ExternalServiceException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error(
        "ExternalServiceException: error to call service {} with detail {} - TraceId: {}",
        e.getService(),
        e.getDetail(),
        traceId);
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "External Service Error",
            String.format("Error to call service %s", e.getService()),
            HttpStatus.SERVICE_UNAVAILABLE.value(),
            "https://example.com/external-service-error",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problemDetails);
  }

  @ExceptionHandler(RestClientException.class)
  public ResponseEntity<ProblemDetails> handleRestClientException(
      RestClientException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error("RestClientException: {} - TraceId: {}", e.getMessage(), traceId, e);
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "External Service Error",
            "Error to call service",
            HttpStatus.SERVICE_UNAVAILABLE.value(),
            "https://example.com/external-service-error",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problemDetails);
  }

  @ExceptionHandler(HttpServerErrorException.class)
  public ResponseEntity<ProblemDetails> handleHttpServerErrorException(
      HttpServerErrorException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error("HttpServerErrorException: {} - TraceId: {}", e.getStatusText(), traceId, e);
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "External Service Error",
            "Error to call service",
            HttpStatus.SERVICE_UNAVAILABLE.value(),
            "https://example.com/external-service-error",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problemDetails);
  }

  private static String getTraceId() {
    return MDC.get("traceId") != null ? MDC.get("traceId") : "no-trace";
  }
}
