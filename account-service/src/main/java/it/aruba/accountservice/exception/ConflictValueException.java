package it.aruba.accountservice.exception;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class ConflictValueException extends RuntimeException {
  private UUID entityId;
  private String detail;
}
