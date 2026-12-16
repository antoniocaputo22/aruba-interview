package it.aruba.receiptservice.repository;

import it.aruba.receiptservice.entity.ReceiptLine;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReceiptLineRepository extends JpaRepository<ReceiptLine, UUID> {}
