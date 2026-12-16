package it.aruba.accountservice.exception;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class EntityNotFoundException extends RuntimeException {
  private EntitiesException entity;
  private Serializable requestId;
}
