package it.aruba.accountservice.exception;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class EntityNotFoundException extends RuntimeException {
  private EntitiesException entity;
  private UUID requestId;
}
