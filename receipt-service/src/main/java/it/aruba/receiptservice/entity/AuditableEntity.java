package it.aruba.receiptservice.entity;

import jakarta.persistence.MappedSuperclass;
import java.time.LocalDateTime;
import lombok.Getter;
import org.springframework.data.annotation.LastModifiedDate;

@MappedSuperclass
@Getter
public abstract class AuditableEntity extends CreatedAtEntity {

  @LastModifiedDate private LocalDateTime updatedAt;
}
