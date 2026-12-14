package it.aruba.accountservice.handler;

import it.aruba.accountservice.mapper.ProblemDetailMapper;
import it.aruba.accountservice.model.ProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {
  private final ProblemDetailMapper problemDetailMapper;

  @ExceptionHandler(RuntimeException.class)
  public ResponseEntity<ProblemDetails> handleRuntimeException(
      RuntimeException e, HttpServletRequest request) {
    String traceId = getTraceId();
    log.error("RuntimeException: An error occurred - TraceId: {}", traceId);
    String detail = "An error occurred while processing the request.";
    ProblemDetails problemDetails =
        problemDetailMapper.toProblemDetails(
            "Internal Server Error",
            detail,
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "https://example.com/internal-server-error",
            request.getRequestURI(),
            traceId,
            null);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problemDetails);
  }

  private static String getTraceId() {
    return MDC.get("traceId") != null ? MDC.get("traceId") : "no-trace";
  }
}
