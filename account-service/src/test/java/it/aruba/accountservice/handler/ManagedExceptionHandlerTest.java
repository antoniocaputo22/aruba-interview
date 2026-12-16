package it.aruba.accountservice.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.exception.EntitiesException;
import it.aruba.accountservice.exception.EntityAlreadyExistException;
import it.aruba.accountservice.mapper.ProblemDetailMapper;
import it.aruba.accountservice.model.ProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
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
class ManagedExceptionHandlerTest {

  @Mock private ProblemDetailMapper problemDetailMapper;
  @Mock private HttpServletRequest request;

  @InjectMocks private ManagedExceptionHandler handler;

  @AfterEach
  void clearTraceId() {
    MDC.remove("traceId");
  }

  @Test
  void handleEntityAlreadyExistExceptionReturnsConflictProblemDetails() {
    UUID existingId = UUID.randomUUID();
    EntityAlreadyExistException exception =
        new EntityAlreadyExistException(EntitiesException.ORGANIZATION, existingId);
    ProblemDetails problemDetails = new ProblemDetails();
    when(request.getRequestURI()).thenReturn("/account-service/api/v1/organizations");
    when(problemDetailMapper.toProblemDetails(
            "Entity Already Exists",
            "The entity Organization with id %s already exists.".formatted(existingId),
            HttpStatus.CONFLICT.value(),
            "https://example.com/entity-already-exists",
            "/account-service/api/v1/organizations",
            "no-trace",
            null))
        .thenReturn(problemDetails);

    ResponseEntity<ProblemDetails> response =
        handler.handleEntityAlreadyExistException(exception, request);

    assertAll(
        () -> assertEquals(HttpStatus.CONFLICT, response.getStatusCode()),
        () -> assertSame(problemDetails, response.getBody()));
    verify(problemDetailMapper)
        .toProblemDetails(
            "Entity Already Exists",
            "The entity Organization with id %s already exists.".formatted(existingId),
            HttpStatus.CONFLICT.value(),
            "https://example.com/entity-already-exists",
            "/account-service/api/v1/organizations",
            "no-trace",
            null);
  }

  @Test
  void handleEntityAlreadyExistExceptionUsesTraceIdFromMdc() {
    UUID existingId = UUID.randomUUID();
    EntityAlreadyExistException exception =
        new EntityAlreadyExistException(EntitiesException.PRODUCT, existingId);
    MDC.put("traceId", "trace-123");
    when(request.getRequestURI()).thenReturn("/account-service/api/v1/products");

    handler.handleEntityAlreadyExistException(exception, request);

    verify(problemDetailMapper)
        .toProblemDetails(
            "Entity Already Exists",
            "The entity Product with id %s already exists.".formatted(existingId),
            HttpStatus.CONFLICT.value(),
            "https://example.com/entity-already-exists",
            "/account-service/api/v1/products",
            "trace-123",
            null);
  }
}
