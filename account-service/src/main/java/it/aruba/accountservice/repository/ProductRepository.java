package it.aruba.accountservice.repository;

import it.aruba.accountservice.entity.Product;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

  @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
  @org.springframework.data.jpa.repository.Query("SELECT p FROM Product p WHERE p.id = :id")
  Optional<Product> findByIdForUpdate(UUID id);

  Optional<Product> findByName(String name);
}
