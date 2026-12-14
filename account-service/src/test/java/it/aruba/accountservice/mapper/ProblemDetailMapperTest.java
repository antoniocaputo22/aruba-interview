package it.aruba.accountservice.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.aruba.accountservice.model.ProblemDetails;
import it.aruba.accountservice.model.ValidationError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

class ProblemDetailMapperTest {

  private final ProblemDetailMapper mapper = Mappers.getMapper(ProblemDetailMapper.class);

  @Test
  void mapsProblemDetailsAndFieldValidationErrors() {
    ValidationError error = mapper.toValidationError(new FieldError("request", "identifier", "required"));
    ProblemDetails problem =
        mapper.toProblemDetails(
            "Bad Request", "Invalid request", 400, "about:blank", "/organizations", "trace-1",
            java.util.List.of(error));

    assertEquals("Bad Request", problem.getTitle());
    assertEquals(400, problem.getStatus());
    assertEquals("trace-1", problem.getTraceId());
    assertEquals("identifier", problem.getValidationErrors().get(0).getField());
    assertEquals("required", problem.getValidationErrors().get(0).getMessage());
  }

  @Test
  void mapsObjectErrorsAndNestedPropertyPaths() {
    ValidationError objectError =
        mapper.toValidationError(new ObjectError("request", "request invalid"));
    assertEquals("request", objectError.getField());
    assertEquals("request invalid", objectError.getMessage());

    @SuppressWarnings("unchecked")
    ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
    Path path = mock(Path.class);
    when(path.toString()).thenReturn("root.address.postalCode");
    when(violation.getPropertyPath()).thenReturn(path);
    when(violation.getMessage()).thenReturn("invalid");

    ValidationError pathError = mapper.toValidationError(violation);
    assertEquals("postalCode", pathError.getField());
    assertEquals("invalid", pathError.getMessage());
  }
}
