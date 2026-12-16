package it.aruba.receiptservice.writer;

import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.mapper.ReceiptLineMapper;
import it.aruba.receiptservice.repository.ReceiptLineRepository;
import it.aruba.receiptservice.repository.ReceiptRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReceiptLineWriter {
  private final ReceiptLineRepository repository;
  private final ReceiptRepository receiptRepository;
  private final ReceiptLineMapper mapper;

  public List<ReceiptLineDTO> saveAll(List<ReceiptLineDTO> lines, java.util.UUID receiptId) {
    var receipt = receiptRepository.getReferenceById(receiptId);
    return repository.saveAll(lines.stream().map(line -> mapper.toEntity(line, receipt)).toList())
        .stream().map(mapper::toDTO).toList();
  }
}
