package it.aruba.accountservice.producer;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccountEventProducer {
  private final KafkaTemplate<String, String> kafkaTemplate;

  @Value("${configuration.kafka.topics.account-events}")
  String topic;

  public CompletableFuture<SendResult<String, String>> publish(
      UUID organizationId, String payload) {
    log.info("Publishing account event for organization {}", organizationId);
    return kafkaTemplate.send(topic, organizationId.toString(), payload);
  }
}
