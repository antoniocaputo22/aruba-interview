package it.aruba.accountservice;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import it.aruba.accountservice.producer.AccountEventProducer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("junit")
class AccountServiceApplicationTests {

  private static final String API_BASE_PATH = "/account-service/api/v1";

  @Autowired private MockMvc mockMvc;
  @MockitoBean private AccountEventProducer accountEventProducer;
  @MockitoBean private KafkaAdmin kafkaAdmin;

  @Test
  void openApiSpecificationAndSwaggerConfigUseTheApplicationContextPath() throws Exception {
    mockMvc
        .perform(
            get(API_BASE_PATH + "/openapi.yml")
                .contextPath(API_BASE_PATH)
                .servletPath("/openapi.yml"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("url: " + API_BASE_PATH)));

    mockMvc
        .perform(
            get(API_BASE_PATH + "/v3/api-docs/swagger-config")
                .contextPath(API_BASE_PATH)
                .servletPath("/v3/api-docs/swagger-config"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.urls[0].url").value(API_BASE_PATH + "/openapi.yml"));
  }

  @Test
  void actuatorHealthIsExposedUnderTheApplicationContextPath() throws Exception {
    mockMvc
        .perform(
            get(API_BASE_PATH + "/actuator/health")
                .contextPath(API_BASE_PATH)
                .servletPath("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value("UP"));
  }

}
