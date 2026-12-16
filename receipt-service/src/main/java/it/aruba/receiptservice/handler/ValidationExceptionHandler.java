package it.aruba.receiptservice.handler;

import it.aruba.receiptservice.exception.ValidationRequestException;
import it.aruba.receiptservice.mapper.ProblemDetailMapper;
import it.aruba.receiptservice.model.ProblemDetails;
import it.aruba.receiptservice.model.ValidationError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@Slf4j
public class ValidationExceptionHandler {

  private final ProblemDetailMapper problemDetailMapper;

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetails> handleMethodArgumentNotValidException(
      MethodArgumentNotValidException e, HttpServletRequest request) {
    List<ValidationError> validationErrors = new ArrayList<>();
    e.getBindingResult()
        .getFieldErrors()
        .forEach(error -> validationErrors.add(problemDetailMapper.toValidationError(error)));
    e.getBindingResult()
        .getGlobalErrors()
        .forEach(error -> validationErrors.add(problemDetailMapper.toValidationError(error)));
    return validationError(validationErrors, request, e);
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ProblemDetails> handleHandlerMethodValidationException(
      HandlerMethodValidationException e, HttpServletRequest request) {
    List<ValidationError> validationErrors = new ArrayList<>();
    e.getParameterValidationResults()
        .forEach(result ->
            result
                .getResolvableErrors()
                .forEach(error ->
                    validationErrors.add(problemDetailMapper.toValidationError(result, error))));
    return validationError(validationErrors, request, e);
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ProblemDetails> handleConstraintViolationException(
      ConstraintViolationException e, HttpServletRequest request) {
    List<ValidationError> validationErrors = new ArrayList<>();
    e.getConstraintViolations()
        .forEach(
            violation -> validationErrors.add(problemDetailMapper.toValidationError(violation)));
    return validationError(validationErrors, request, e);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ProblemDetails> handleMethodArgumentTypeMismatchException(
      MethodArgumentTypeMismatchException e, HttpServletRequest request) {
    return validationError(List.of(problemDetailMapper.toValidationError(e)), request, e);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ProblemDetails> handleMissingServletRequestParameterException(
      MissingServletRequestParameterException e, HttpServletRequest request) {
    return validationError(List.of(problemDetailMapper.toValidationError(e)), request, e);
  }

  @ExceptionHandler(ValidationRequestException.class)
  public ResponseEntity<ProblemDetails> handleValidationRequestException(
      ValidationRequestException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error("ValidationRequestException - TraceId: {}, detail={}", traceId, e.getDetail());
    ProblemDetails error =
        problemDetailMapper.toProblemDetails(
            "Invalid Request",
            e.getDetail(),
            HttpStatus.BAD_REQUEST.value(),
            "https://example.com/invalid-request",
            request.getRequestURI(),
            traceId,
            List.of());
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  private ResponseEntity<ProblemDetails> validationError(
      List<ValidationError> validationErrors, HttpServletRequest request, Exception exception) {
    String traceId = getTraceId();
    log.error(
        "Validation error - TraceId: {}, path={}, exception={}, validationErrors={}",
        traceId,
        request.getRequestURI(),
        exception.getClass().getSimpleName(),
        validationErrors);

    ProblemDetails error =
        problemDetailMapper.toProblemDetails(
            "Invalid Request",
            "One or more request values are invalid.",
            HttpStatus.BAD_REQUEST.value(),
            "https://example.com/invalid-request",
            request.getRequestURI(),
            traceId,
            validationErrors);
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
  }

  private static String getTraceId() {
    return MDC.get("traceId") != null ? MDC.get("traceId") : "no-trace";
  }
}
