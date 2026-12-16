package it.aruba.receiptservice.reader;

import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.mapper.ReceiptMapper;
import it.aruba.receiptservice.repository.ReceiptRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ReceiptReader {
  private final ReceiptRepository receiptRepository;
  private final ReceiptMapper receiptMapper;

  @Transactional(readOnly = true)
  public Optional<ReceiptDTO> findById(UUID id) {
    return receiptRepository.findById(id).map(receiptMapper::convertToDTO);
  }

  @Transactional(readOnly = true)
  public Optional<ReceiptDTO> findCancellationByOriginalReceiptId(UUID originalReceiptId) {
    return receiptRepository.findByOriginalReceipt_Id(originalReceiptId).map(receiptMapper::convertToDTO);
  }
}
