package it.aruba.receiptservice.mapper;

import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptEventLinePayloadDTO;
import it.aruba.receiptservice.dto.ReceiptEventPayloadDTO;
import it.aruba.receiptservice.dto.ReceiptLineDTO;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReceiptEventPayloadMapper {

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id")
  @Mapping(target = "organizationId", source = "organizationId")
  @Mapping(target = "cashRegisterId", source = "cashRegisterId")
  @Mapping(target = "receiptNumber", source = "receiptNumber")
  @Mapping(target = "receiptType", source = "receiptType")
  @Mapping(target = "paymentMethod", source = "paymentMethod")
  @Mapping(target = "customerName", source = "customerName")
  @Mapping(target = "originalReceiptId", source = "originalReceiptId")
  @Mapping(target = "subtotal", source = "subtotal")
  @Mapping(target = "vatTotal", source = "vatTotal")
  @Mapping(target = "total", source = "total")
  @Mapping(target = "issuedAt", source = "issuedAt")
  @Mapping(target = "createdAt", source = "createdAt")
  @Mapping(target = "lines", source = "lines")
  ReceiptEventPayloadDTO toEventPayload(ReceiptDTO receipt);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "description", source = "description")
  @Mapping(target = "quantity", source = "quantity")
  @Mapping(target = "unitPrice", source = "unitPrice")
  @Mapping(target = "vatRate", source = "vatRate")
  @Mapping(target = "subtotal", source = "subtotal")
  @Mapping(target = "vatAmount", source = "vatAmount")
  @Mapping(target = "total", source = "total")
  ReceiptEventLinePayloadDTO toEventPayload(ReceiptLineDTO line);
}
