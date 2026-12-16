package it.aruba.receiptservice.repository;

import it.aruba.receiptservice.entity.Receipt;
import java.util.UUID;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReceiptRepository extends JpaRepository<Receipt, UUID> {
  @Override
  @org.springframework.data.jpa.repository.EntityGraph(attributePaths = "lines")
  Optional<Receipt> findById(UUID id);

  @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"lines", "originalReceipt"})
  Optional<Receipt> findByOriginalReceipt_Id(UUID originalReceiptId);
}
