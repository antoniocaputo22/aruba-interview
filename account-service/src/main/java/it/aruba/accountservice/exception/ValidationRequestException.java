package it.aruba.accountservice.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class ValidationRequestException extends RuntimeException {
  private String detail;
}
