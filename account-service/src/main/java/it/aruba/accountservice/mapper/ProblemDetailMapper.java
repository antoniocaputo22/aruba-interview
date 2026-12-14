package it.aruba.accountservice.mapper;

import it.aruba.accountservice.model.ProblemDetails;
import it.aruba.accountservice.model.ValidationError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Path;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Mapper(componentModel = "spring")
public interface ProblemDetailMapper {
  ProblemDetails toProblemDetails(
      String title,
      String detail,
      int status,
      String type,
      String instance,
      String traceId,
      List<ValidationError> validationErrors);

  @Mapping(target = "message", source = "defaultMessage")
  ValidationError toValidationError(FieldError fieldError);

  @Mapping(target = "field", source = "objectName")
  @Mapping(target = "message", source = "defaultMessage")
  ValidationError toValidationError(ObjectError objectError);

  @Mapping(target = "message", source = "messageSourceResolvable.defaultMessage")
  @Mapping(target = "field", source = "parameterValidationResult.methodParameter.parameterName")
  @Mapping(
      target = "code",
      source = "parameterValidationResult.methodParameter.parameterType.simpleName")
  ValidationError toValidationError(
      ParameterValidationResult parameterValidationResult,
      MessageSourceResolvable messageSourceResolvable);

  @Mapping(target = "code", ignore = true)
  @Mapping(target = "field", source = "propertyPath", qualifiedByName = "propertyPathToString")
  @Mapping(target = "message", source = "message")
  ValidationError toValidationError(ConstraintViolation<?> constraintViolation);

  @Named("propertyPathToString")
  default String propertyName(Path propertyPath) {
    String path = propertyPath.toString();
    int lastDot = path.lastIndexOf('.');
    return lastDot < 0 ? path : path.substring(lastDot + 1);
  }

  @Mapping(target = "field", source = "name")
  @Mapping(target = "code", source = "propertyName")
  ValidationError toValidationError(MethodArgumentTypeMismatchException exception);

  @Mapping(target = "field", source = "parameterName")
  @Mapping(target = "code", source = "parameterType")
  ValidationError toValidationError(MissingServletRequestParameterException exception);
}
