package it.aruba.receiptservice.mapper;

import it.aruba.receiptservice.dto.IdempotencyRecordDTO;
import it.aruba.receiptservice.entity.IdempotencyRecord;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface IdempotencyRecordMapper {

  IdempotencyRecordDTO convertToDTO(IdempotencyRecord record);
}
