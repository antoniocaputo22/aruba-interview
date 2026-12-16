package it.aruba.receiptservice.mapper;

import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.entity.IdempotencyRecord;
import it.aruba.receiptservice.entity.Receipt;
import it.aruba.receiptservice.entity.OperationType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface IdempotencyPersistenceMapper {
  @Mapping(target = "receipt", source = "receipt")
  @Mapping(target = "organizationId", source = "dto.organizationId")
  @Mapping(target = "operationType", source = "operationType")
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  IdempotencyRecord toEntity(IdempotencyRecordDTO dto, Receipt receipt, OperationType operationType);
}
