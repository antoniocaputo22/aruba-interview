package it.aruba.receiptservice.repository;

import it.aruba.receiptservice.entity.Receipt;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReceiptRepository extends JpaRepository<Receipt, UUID> {}
