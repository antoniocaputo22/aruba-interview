package it.aruba.accountservice;

import it.aruba.accountservice.producer.AccountEventProducer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("junit")
class AccountServiceApplicationTests {

  @MockitoBean private AccountEventProducer accountEventProducer;
  @MockitoBean private KafkaAdmin kafkaAdmin;

	@Test
	void contextLoads() {
	}

}
