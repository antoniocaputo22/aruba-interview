package it.aruba.receiptservice.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import it.aruba.receiptservice.exception.ValidationRequestException;
import it.aruba.receiptservice.mapper.ProblemDetailMapper;
import it.aruba.receiptservice.model.ProblemDetails;
import it.aruba.receiptservice.model.ValidationError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@ExtendWith(MockitoExtension.class)
class ValidationExceptionHandlerTest {

  @Mock private ProblemDetailMapper problemDetailMapper;
  @Mock private HttpServletRequest request;

  @InjectMocks private ValidationExceptionHandler handler;

  private ProblemDetails problemDetails;

  @AfterEach
  void clearTraceId() {
    MDC.remove("traceId");
  }

  @Test
  void handleMethodArgumentNotValidExceptionMapsFieldAndGlobalErrors() {
    FieldError fieldError = new FieldError("organization", "identifier", "must not be blank");
    ObjectError globalError = new ObjectError("organization", "invalid organization");
    BindingResult bindingResult = org.mockito.Mockito.mock(BindingResult.class);
    MethodArgumentNotValidException exception =
        org.mockito.Mockito.mock(MethodArgumentNotValidException.class);
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/organizations");
    when(exception.getBindingResult()).thenReturn(bindingResult);
    when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));
    when(bindingResult.getGlobalErrors()).thenReturn(List.of(globalError));
    prepareProblemDetails();
    when(problemDetailMapper.toValidationError(fieldError)).thenReturn(new ValidationError());
    when(problemDetailMapper.toValidationError(globalError)).thenReturn(new ValidationError());

    ResponseEntity<ProblemDetails> response =
        handler.handleMethodArgumentNotValidException(exception, request);

    assertBadRequest(response, 2);
    verify(problemDetailMapper).toValidationError(fieldError);
    verify(problemDetailMapper).toValidationError(globalError);
  }

  @Test
  void handleHandlerMethodValidationExceptionMapsResolvableErrors() {
    ParameterValidationResult validationResult =
        org.mockito.Mockito.mock(ParameterValidationResult.class);
    org.springframework.context.MessageSourceResolvable validationError =
        org.mockito.Mockito.mock(org.springframework.context.MessageSourceResolvable.class);
    HandlerMethodValidationException exception =
        org.mockito.Mockito.mock(HandlerMethodValidationException.class);
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/organizations");
    when(exception.getParameterValidationResults()).thenReturn(List.of(validationResult));
    when(validationResult.getResolvableErrors()).thenReturn(List.of(validationError));
    prepareProblemDetails();
    when(problemDetailMapper.toValidationError(validationResult, validationError))
        .thenReturn(new ValidationError());

    ResponseEntity<ProblemDetails> response =
        handler.handleHandlerMethodValidationException(exception, request);

    assertBadRequest(response, 1);
    verify(problemDetailMapper).toValidationError(validationResult, validationError);
  }

  @Test
  void handleConstraintViolationExceptionMapsViolations() {
    @SuppressWarnings("unchecked")
    ConstraintViolation<Object> violation = org.mockito.Mockito.mock(ConstraintViolation.class);
    ConstraintViolationException exception =
        new ConstraintViolationException("invalid", Set.of(violation));
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/organizations");
    prepareProblemDetails();
    when(problemDetailMapper.toValidationError(violation)).thenReturn(new ValidationError());

    ResponseEntity<ProblemDetails> response =
        handler.handleConstraintViolationException(exception, request);

    assertBadRequest(response, 1);
    verify(problemDetailMapper).toValidationError(violation);
  }

  @Test
  void handleMethodArgumentTypeMismatchExceptionMapsSingleError() {
    MethodArgumentTypeMismatchException exception =
        org.mockito.Mockito.mock(MethodArgumentTypeMismatchException.class);
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/organizations");
    prepareProblemDetails();
    when(problemDetailMapper.toValidationError(exception)).thenReturn(new ValidationError());

    ResponseEntity<ProblemDetails> response =
        handler.handleMethodArgumentTypeMismatchException(exception, request);

    assertBadRequest(response, 1);
    verify(problemDetailMapper).toValidationError(exception);
  }

  @Test
  void handleMissingServletRequestParameterExceptionMapsSingleError() {
    MissingServletRequestParameterException exception =
        org.mockito.Mockito.mock(MissingServletRequestParameterException.class);
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/organizations");
    prepareProblemDetails();
    when(problemDetailMapper.toValidationError(exception)).thenReturn(new ValidationError());

    ResponseEntity<ProblemDetails> response =
        handler.handleMissingServletRequestParameterException(exception, request);

    assertBadRequest(response, 1);
    verify(problemDetailMapper).toValidationError(exception);
  }

  @Test
  void handleCalculatedAmountValidationExceptionAsBadRequest() {
    ValidationRequestException exception =
        new ValidationRequestException("Receipt total exceeds the supported value.");
    when(request.getRequestURI()).thenReturn("/receipt-service/api/v1/receipts");
    prepareProblemDetails();

    ResponseEntity<ProblemDetails> response =
        handler.handleValidationRequestException(exception, request);

    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertSame(problemDetails, response.getBody());
    verify(problemDetailMapper)
        .toProblemDetails(
            eq("Invalid Request"),
            eq("Receipt total exceeds the supported value."),
            eq(HttpStatus.BAD_REQUEST.value()),
            eq("https://example.com/invalid-request"),
            eq("/receipt-service/api/v1/receipts"),
            eq("no-trace"),
            eq(List.of()));
  }

  private void prepareProblemDetails() {
    problemDetails = new ProblemDetails();
    when(problemDetailMapper.toProblemDetails(
            anyString(), anyString(), anyInt(), anyString(), anyString(), anyString(), anyList()))
        .thenReturn(problemDetails);
  }

  private void assertBadRequest(ResponseEntity<ProblemDetails> response, int validationErrorCount) {
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertSame(problemDetails, response.getBody());
    verify(problemDetailMapper)
        .toProblemDetails(
            eq("Invalid Request"),
            eq("One or more request values are invalid."),
            eq(HttpStatus.BAD_REQUEST.value()),
            eq("https://example.com/invalid-request"),
            eq("/receipt-service/api/v1/organizations"),
            eq("no-trace"),
            argThat((List<ValidationError> errors) -> errors.size() == validationErrorCount));
  }
}
