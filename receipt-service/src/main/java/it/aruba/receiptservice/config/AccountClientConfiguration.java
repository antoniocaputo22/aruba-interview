package it.aruba.receiptservice.config;

import it.aruba.receiptservice.client.invoker.ApiClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AccountClientConfiguration {

  @Bean
  public ApiClient accountApiClient(
      @Value("${configuration.services.account.base-url}") String baseUrl) {

    ApiClient apiClient = new ApiClient();
    apiClient.setBasePath(baseUrl);

    return apiClient;
  }
}
