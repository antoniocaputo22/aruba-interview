package it.aruba.receiptservice.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AccountClientConfigurationTest {

  @Test
  void appendsAccountServiceContextPathToOrigin() {
    var apiClient = new AccountClientConfiguration().accountApiClient("http://account-service:8080");

    assertEquals(
        "http://account-service:8080/account-service/api/v1",
        apiClient.getBasePath());
  }
}
