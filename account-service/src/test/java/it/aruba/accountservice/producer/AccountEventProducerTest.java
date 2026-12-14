package it.aruba.accountservice.producer;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AccountEventProducerTest {

  @Mock private KafkaTemplate<String, String> kafkaTemplate;

  @InjectMocks private AccountEventProducer producer;

  @Test
  void publishSendsOrganizationIdAsKeyAndReturnsKafkaResult() {
    UUID organizationId = UUID.randomUUID();
    String payload = "{\"event\":\"organization-created\"}";
    CompletableFuture<SendResult<String, String>> result = new CompletableFuture<>();
    ReflectionTestUtils.setField(producer, "topic", "account.events");
    when(kafkaTemplate.send("account.events", organizationId.toString(), payload)).thenReturn(result);

    CompletableFuture<SendResult<String, String>> published =
        producer.publish(organizationId, payload);

    assertSame(result, published);
    verify(kafkaTemplate).send("account.events", organizationId.toString(), payload);
  }
}
