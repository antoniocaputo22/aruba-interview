package it.aruba.receiptservice.mapper;

import it.aruba.receiptservice.dto.ReceiptDTO;
import it.aruba.receiptservice.dto.ReceiptLineDTO;
import it.aruba.receiptservice.entity.IdempotencyRecord;
import it.aruba.receiptservice.entity.Receipt;
import it.aruba.receiptservice.entity.ReceiptType;
import it.aruba.receiptservice.model.CreateReceiptRequest;
import it.aruba.receiptservice.model.ReceiptLineRequest;
import it.aruba.receiptservice.model.ReceiptLineResponse;
import it.aruba.receiptservice.model.ReceiptResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.mapstruct.*;

@Mapper(
    componentModel = "spring",
    uses = {IdempotencyRecordMapper.class, ReceiptLineMapper.class})
public interface ReceiptMapper {

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organizationId", source = "request.organizationId")
  @Mapping(target = "cashRegisterId", source = "request.cashRegisterId")
  @Mapping(target = "customerName", source = "request.customerName")
  @Mapping(target = "paymentMethod", source = "request.paymentMethod")
  @Mapping(target = "lines", source = "request.lines")
  @Mapping(target = "creationIdempotencyRecord.idempotencyKey", source = "idempotencyKey")
  ReceiptDTO convertToDTO(CreateReceiptRequest request, String idempotencyKey);

  @AfterMapping
  default void setCreationIdempotencyOrganizationId(
      @MappingTarget ReceiptDTO receipt, CreateReceiptRequest request) {
    receipt.getCreationIdempotencyRecord().setOrganizationId(request.getOrganizationId());
  }

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "id", source = "id")
  @Mapping(target = "cancellationIdempotencyRecord.idempotencyKey", source = "idempotencyKey")
  ReceiptDTO convertToDTO(UUID id, String idempotencyKey);

  @Mapping(target = "vatAmount", ignore = true)
  @Mapping(target = "total", ignore = true)
  @Mapping(target = "subtotal", ignore = true)
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "vatRate", source = "vatRate", qualifiedByName = "convertVatRate")
  ReceiptLineDTO convertToDTO(ReceiptLineRequest line);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organizationId", source = "receipt.organizationId")
  @Mapping(target = "cashRegisterId", source = "receipt.cashRegisterId")
  @Mapping(
      target = "receiptType",
      expression =
          "java(receipt.getReceiptType() == null ? ReceiptType.SALE : receipt.getReceiptType())")
  @Mapping(target = "paymentMethod", source = "receipt.paymentMethod")
  @Mapping(target = "customerName", source = "receipt.customerName")
  @Mapping(target = "subtotal", source = "receipt.subtotal")
  @Mapping(target = "vatTotal", source = "receipt.vatTotal")
  @Mapping(target = "total", source = "receipt.total")
  @Mapping(target = "issuedAt", expression = "java(java.time.LocalDateTime.now())")
  @Mapping(target = "receiptNumber", source = "receiptNumber")
  Receipt convertToEntity(ReceiptDTO receipt, Long receiptNumber);

  @Mapping(target = "creationIdempotencyRecord", ignore = true)
  @Mapping(target = "cancellationIdempotencyRecord", ignore = true)
  @Mapping(target = "originalReceiptId", source = "originalReceipt.id")
  ReceiptDTO convertToDTO(Receipt receipt);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organizationId", source = "original.organizationId")
  @Mapping(target = "cashRegisterId", source = "original.cashRegisterId")
  @Mapping(target = "receiptType", constant = "CANCELLATION")
  @Mapping(target = "paymentMethod", source = "original.paymentMethod")
  @Mapping(target = "customerName", source = "original.customerName")
  @Mapping(target = "originalReceiptId", source = "original.id")
  @Mapping(target = "subtotal", expression = "java(original.getSubtotal().negate())")
  @Mapping(target = "vatTotal", expression = "java(original.getVatTotal().negate())")
  @Mapping(target = "total", expression = "java(original.getTotal().negate())")
  @Mapping(target = "lines", source = "original.lines", qualifiedByName = "toCancellationLines")
  @Mapping(
      target = "cancellationIdempotencyRecord",
      source = "request.cancellationIdempotencyRecord")
  ReceiptDTO toCancellation(ReceiptDTO original, ReceiptDTO request);

  @Named("toCancellationLines")
  @IterableMapping(qualifiedByName = "toCancellationLine")
  List<ReceiptLineDTO> toCancellationLines(List<ReceiptLineDTO> lines);

  @Named("toCancellationLine")
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "quantity", expression = "java(line.getQuantity().negate())")
  @Mapping(target = "subtotal", expression = "java(line.getSubtotal().negate())")
  @Mapping(target = "vatAmount", expression = "java(line.getVatAmount().negate())")
  @Mapping(target = "total", expression = "java(line.getTotal().negate())")
  ReceiptLineDTO toCancellationLine(ReceiptLineDTO line);

  @Named("convertVatRate")
  default BigDecimal convertVatRate(ReceiptLineRequest.VatRateEnum vatRate) {
    return vatRate.getValue();
  }

  @Mapping(target = "originalReceiptId", source = "receipt.originalReceiptId")
  ReceiptResponse convertToResponse(ReceiptDTO receipt);

  @Mapping(target = "vatRate", source = "vatRate", qualifiedByName = "convertVatRateEnum")
  ReceiptLineResponse convertToResponse(ReceiptLineDTO line);

  @Named("convertVatRateEnum")
  default ReceiptLineResponse.VatRateEnum convertVatRate(BigDecimal vatRate) {
    return ReceiptLineResponse.VatRateEnum.fromValue(
        vatRate.setScale(0, RoundingMode.UNNECESSARY));
  }

  @Mapping(target = "vatTotal", source = "record.receipt.vatTotal")
  @Mapping(target = "total", source = "record.receipt.total")
  @Mapping(target = "subtotal", source = "record.receipt.subtotal")
  @Mapping(target = "receiptType", source = "record.receipt.receiptType")
  @Mapping(target = "receiptNumber", source = "record.receipt.receiptNumber")
  @Mapping(target = "paymentMethod", source = "record.receipt.paymentMethod")
  @Mapping(target = "originalReceiptId", source = "record.receipt.originalReceipt.id")
  @Mapping(target = "lines", source = "record.receipt.lines")
  @Mapping(target = "issuedAt", source = "record.receipt.issuedAt")
  @Mapping(target = "customerName", source = "record.receipt.customerName")
  @Mapping(target = "cashRegisterId", source = "record.receipt.cashRegisterId")
  @Mapping(
      target = "creationIdempotencyRecord",
      source = "record",
      conditionExpression =
          "java(it.aruba.receiptservice.entity.OperationType.CREATE_RECEIPT.equals(record.getOperationType()))")
  @Mapping(target = "id", source = "record.receipt.id")
  @Mapping(
      target = "cancellationIdempotencyRecord",
      source = "record",
      conditionExpression =
          "java(it.aruba.receiptservice.entity.OperationType.CANCEL_RECEIPT.equals(record.getOperationType()))")
  ReceiptDTO convertToDTO(IdempotencyRecord record);

  @Mapping(target = "vatRate", ignore = true)
  @Mapping(target = "unitPrice", ignore = true)
  @Mapping(target = "quantity", ignore = true)
  @Mapping(target = "id", ignore = true)
  @Mapping(target = "description", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  void valorizeCalculateValues(
      @MappingTarget ReceiptLineDTO line,
      BigDecimal subtotal,
      BigDecimal vatAmount,
      BigDecimal total);

  @BeanMapping(ignoreByDefault = true)
  @Mapping(target = "organizationId", source = "original.organizationId")
  @Mapping(
      target = "cancellationIdempotencyRecord.organizationId",
      source = "original.organizationId")
  @Mapping(target = "cancellationIdempotencyRecord.requestHash", source = "requestHash")
  void updateCancelReceiptRequest(
      @MappingTarget ReceiptDTO receiptToCancel, ReceiptDTO original, String requestHash);
}
