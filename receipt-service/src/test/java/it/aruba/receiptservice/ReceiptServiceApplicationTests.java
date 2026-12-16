package it.aruba.receiptservice;

import it.aruba.receiptservice.client.AccountServiceClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("junit")
class ReceiptServiceApplicationTests {

  @MockitoBean AccountServiceClient accountServiceClient;

  @Test
  void contextLoads() {}
}
