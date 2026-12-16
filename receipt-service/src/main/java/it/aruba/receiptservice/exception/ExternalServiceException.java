package it.aruba.receiptservice.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class ExternalServiceException extends RuntimeException {
  private String service;
  private String detail;
}
