package it.aruba.receiptservice.writer;

import it.aruba.receiptservice.dto.OutboxEventDTO;
import it.aruba.receiptservice.mapper.OutboxEventMapper;
import it.aruba.receiptservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxWriter {
  private final OutboxEventRepository repository;
  private final OutboxEventMapper mapper;

  public void save(OutboxEventDTO event) {
    repository.save(mapper.convertToEntity(event));
  }
}
