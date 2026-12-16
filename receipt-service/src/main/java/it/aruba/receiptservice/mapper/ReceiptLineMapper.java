package it.aruba.receiptservice.mapper;

import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.entity.Receipt;
import it.aruba.receiptservice.entity.ReceiptLine;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReceiptLineMapper {
  @Mapping(target = "receipt", source = "receipt")
  @Mapping(target = "description", source = "line.description")
  @Mapping(target = "quantity", source = "line.quantity")
  @Mapping(target = "unitPrice", source = "line.unitPrice")
  @Mapping(target = "vatRate", source = "line.vatRate")
  @Mapping(target = "subtotal", source = "line.subtotal")
  @Mapping(target = "vatAmount", source = "line.vatAmount")
  @Mapping(target = "total", source = "line.total")
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  ReceiptLine toEntity(ReceiptLineDTO line, Receipt receipt);

  ReceiptLineDTO toDTO(ReceiptLine line);

  List<ReceiptLineDTO> toDTO(List<ReceiptLine> lines);
}
