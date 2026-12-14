package it.aruba.accountservice.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum EntitiesException {
  ORGANIZATION("Organization"),
  PRODUCT("Product"),
  ORGANIZATION_PRODUCT("OrganizationProduct");

  private final String entityName;
}
