package it.aruba.receiptservice.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.receiptservice.mapper.ProblemDetailMapper;
import it.aruba.receiptservice.model.ProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

  @Mock private ProblemDetailMapper problemDetailMapper;
  @Mock private HttpServletRequest request;

  @InjectMocks private GlobalExceptionHandler handler;

  @AfterEach
  void clearTraceId() {
    MDC.remove("traceId");
  }

  @Test
  void handleRuntimeExceptionReturnsInternalServerErrorProblemDetails() {
    RuntimeException exception = new IllegalStateException("internal detail");
    ProblemDetails problemDetails = new ProblemDetails();
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/products");
    when(problemDetailMapper.toProblemDetails(
            "Internal Server Error",
            "An error occurred while processing the request.",
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            "https://example.com/internal-server-error",
            "/receipt-service/api/v1/products",
            "no-trace",
            null))
        .thenReturn(problemDetails);

    ResponseEntity<ProblemDetails> response = handler.handleRuntimeException(exception, request);

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    assertSame(problemDetails, response.getBody());
    verify(problemDetailMapper)
        .toProblemDetails(
            "Internal Server Error",
            "An error occurred while processing the request.",
            500,
            "https://example.com/internal-server-error",
            "/receipt-service/api/v1/products",
            "no-trace",
            null);
  }

  @Test
  void handleRuntimeExceptionPropagatesTraceIdFromMdc() {
    MDC.put("traceId", "trace-123");
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/products");

    handler.handleRuntimeException(new RuntimeException("failure"), request);

    verify(problemDetailMapper)
        .toProblemDetails(
            "Internal Server Error",
            "An error occurred while processing the request.",
            500,
            "https://example.com/internal-server-error",
            "/receipt-service/api/v1/products",
            "trace-123",
            null);
  }
}
