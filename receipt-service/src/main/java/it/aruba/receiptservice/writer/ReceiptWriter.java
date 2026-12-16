package it.aruba.receiptservice.writer;

import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.entity.Receipt;
import it.aruba.receiptservice.mapper.ReceiptMapper;
import it.aruba.receiptservice.repository.ReceiptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReceiptWriter {
  private final ReceiptRepository repository;
  private final ReceiptMapper mapper;

  public ReceiptDTO save(ReceiptDTO dto, Long receiptNumber) {
    Receipt entity = mapper.convertToEntity(dto, receiptNumber);
    if (dto.getOriginalReceiptId() != null) {
      entity.setOriginalReceipt(repository.getReferenceById(dto.getOriginalReceiptId()));
    }
    Receipt saved = repository.save(entity);
    return mapper.convertToDTO(saved);
  }
}
