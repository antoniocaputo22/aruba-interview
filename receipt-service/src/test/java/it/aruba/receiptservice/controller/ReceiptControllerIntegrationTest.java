package it.aruba.receiptservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.aruba.receiptservice.client.AccountServiceClient;
import it.aruba.receiptservice.dto.OrganizationAbilitationDTO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.net.URI;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("junit")
@Transactional
class ReceiptControllerIntegrationTest {
  private static final String API_BASE_PATH = "/receipt-service/api/v1";
  private static final UUID ORGANIZATION_ID =
      UUID.fromString("f04f0040-5782-4c79-8b64-52406c1a8b2b");
  private static final String VALID_RECEIPT_REQUEST = """
      {
        "organizationId": "f04f0040-5782-4c79-8b64-52406c1a8b2b",
        "cashRegisterId": "REG-JUNIT",
        "paymentMethod": "CARD",
        "customerName": "JUnit Customer",
        "lines": [{
          "description": "JUnit service",
          "quantity": 2,
          "unitPrice": 10.00,
          "vatRate": 22
        }]
      }
      """;

  @Autowired MockMvc mockMvc;
  @Autowired ObjectMapper objectMapper;
  @Autowired JdbcTemplate jdbcTemplate;
  @PersistenceContext EntityManager entityManager;
  @MockitoBean AccountServiceClient accountServiceClient;

  @Test
  void createsReceiptUsingLiquibaseSeededRegisterAndPersistsOutboxEvent() throws Exception {
    when(accountServiceClient.checkOrganizationProductEligibility(any(), eq("SCONTRINA")))
        .thenReturn(new OrganizationAbilitationDTO(ORGANIZATION_ID, true, true));

    MvcResult result = mockMvc.perform(apiPost("/receipts")
            .header("Idempotency-Key", "junit-create-receipt-001")
            .contentType("application/json")
            .content(VALID_RECEIPT_REQUEST))
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andReturn();

    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    UUID receiptId = UUID.fromString(response.get("id").asText());
    assertThat(URI.create(result.getResponse().getHeader("Location")).getPath())
        .isEqualTo(API_BASE_PATH + "/receipts/" + receiptId);
    assertThat(response.has("creationIdempotencyRecord")).isFalse();
    assertThat(response.has("cancellationIdempotencyRecord")).isFalse();
    assertThat(response.get("receiptNumber").asLong()).isEqualTo(1);
    assertThat(response.get("subtotal").decimalValue()).isEqualByComparingTo("20.00");
    assertThat(response.get("vatTotal").decimalValue()).isEqualByComparingTo("4.40");
    assertThat(response.get("total").decimalValue()).isEqualByComparingTo("24.40");
    assertThat(response.get("lines")).hasSize(1);
    assertThat(response.at("/lines/0/quantity").decimalValue()).isEqualByComparingTo("2");
    assertThat(response.at("/lines/0/subtotal").decimalValue()).isEqualByComparingTo("20.00");
    assertThat(response.at("/lines/0/vatAmount").decimalValue()).isEqualByComparingTo("4.40");
    assertThat(response.at("/lines/0/total").decimalValue()).isEqualByComparingTo("24.40");
    entityManager.flush();
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM receipt", Integer.class)).isEqualTo(1);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM receipt_line", Integer.class)).isEqualTo(1);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM idempotency_record", Integer.class)).isEqualTo(1);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_event", Integer.class)).isEqualTo(1);
    assertThat(jdbcTemplate.queryForObject(
        "SELECT organization_id FROM idempotency_record WHERE idempotency_key = ?",
        String.class,
        "junit-create-receipt-001")).isEqualTo(ORGANIZATION_ID.toString());
    assertThat(jdbcTemplate.queryForObject(
        "SELECT operation_type FROM idempotency_record WHERE idempotency_key = ?",
        String.class,
        "junit-create-receipt-001")).isEqualTo("CREATE_RECEIPT");
    JsonNode issuedPayload = readOutboxPayload(response.get("id").asText());
    assertThat(issuedPayload.get("organizationId").asText())
        .isEqualTo(ORGANIZATION_ID.toString());
    assertThat(issuedPayload.get("cashRegisterId").asText()).isEqualTo("REG-JUNIT");
    assertThat(issuedPayload.get("receiptType").asText()).isEqualTo("SALE");
    assertThat(issuedPayload.at("/lines/0/description").asText()).isEqualTo("JUnit service");
    assertNoInternalIdempotencyData(issuedPayload, "junit-create-receipt-001");

    JsonNode retry = objectMapper.readTree(
        mockMvc.perform(apiPost("/receipts")
                .header("Idempotency-Key", "junit-create-receipt-001")
                .contentType("application/json")
                .content(VALID_RECEIPT_REQUEST))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString());
    assertThat(retry.get("id").asText()).isEqualTo(response.get("id").asText());

    mockMvc.perform(apiPost("/receipts")
            .header("Idempotency-Key", "junit-create-receipt-001")
            .contentType("application/json")
            .content(VALID_RECEIPT_REQUEST.replace("JUnit Customer", "Different Customer")))
        .andExpect(status().isConflict());
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM receipt", Integer.class)).isEqualTo(1);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM receipt_line", Integer.class)).isEqualTo(1);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM idempotency_record", Integer.class)).isEqualTo(1);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_event", Integer.class)).isEqualTo(1);
  }

  @Test
  void returnsNotFoundForMissingReceiptAndCancellationTarget() throws Exception {
    UUID missingId = UUID.randomUUID();

    mockMvc.perform(apiGet("/receipts/" + missingId))
        .andExpect(status().isNotFound());

    mockMvc.perform(apiPost("/receipts/" + missingId + "/cancellation")
            .header("Idempotency-Key", "junit-missing-cancel-001"))
        .andExpect(status().isNotFound());
  }

  @Test
  void requiresIdempotencyKeyForIssuanceAndCancellation() throws Exception {
    mockMvc.perform(apiPost("/receipts")
            .contentType("application/json")
            .content(VALID_RECEIPT_REQUEST))
        .andExpect(status().isBadRequest());

    mockMvc.perform(post("/receipts/{id}/cancellation", UUID.randomUUID()))
        .andExpect(status().isBadRequest());

    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM receipt", Integer.class)).isZero();
  }

  @Test
  void cancellationPersistsNegativeLinesAndSupportsIdempotentRetries() throws Exception {
    when(accountServiceClient.checkOrganizationProductEligibility(any(), eq("SCONTRINA")))
        .thenReturn(new OrganizationAbilitationDTO(ORGANIZATION_ID, true, true));

    MvcResult issuedResult = mockMvc.perform(apiPost("/receipts")
            .header("Idempotency-Key", "junit-cancel-create-001")
            .contentType("application/json")
            .content("""
                {
                  "organizationId": "f04f0040-5782-4c79-8b64-52406c1a8b2b",
                  "cashRegisterId": "REG-JUNIT",
                  "paymentMethod": "CARD",
                  "customerName": "JUnit Customer",
                  "lines": [{
                    "description": "JUnit service",
                    "quantity": 2,
                    "unitPrice": 10.00,
                    "vatRate": 22
                  }]
                }
                """))
        .andExpect(status().isCreated())
        .andReturn();
    UUID originalId =
        UUID.fromString(objectMapper.readTree(issuedResult.getResponse().getContentAsString())
            .get("id").asText());

    entityManager.flush();
    entityManager.clear();
    MvcResult canceledResult = mockMvc.perform(apiPost("/receipts/" + originalId + "/cancellation")
            .header("Idempotency-Key", "junit-cancel-receipt-001"))
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andReturn();
    JsonNode cancellation = objectMapper.readTree(canceledResult.getResponse().getContentAsString());
    UUID cancellationId = UUID.fromString(cancellation.get("id").asText());
    assertThat(URI.create(canceledResult.getResponse().getHeader("Location")).getPath())
        .isEqualTo(API_BASE_PATH + "/receipts/" + cancellationId);
    assertThat(cancellation.get("receiptType").asText()).isEqualTo("CANCELLATION");
    assertThat(cancellation.get("originalReceiptId").asText()).isEqualTo(originalId.toString());
    assertThat(cancellation.get("receiptNumber").asLong()).isEqualTo(2);
    assertThat(cancellation.get("subtotal").decimalValue()).isEqualByComparingTo("-20.00");
    assertThat(cancellation.get("vatTotal").decimalValue()).isEqualByComparingTo("-4.40");
    assertThat(cancellation.get("total").decimalValue()).isEqualByComparingTo("-24.40");
    assertThat(cancellation.at("/lines/0/quantity").decimalValue()).isEqualByComparingTo("-2");
    assertThat(cancellation.at("/lines/0/unitPrice").decimalValue()).isEqualByComparingTo("10.00");
    assertThat(cancellation.at("/lines/0/vatRate").decimalValue()).isEqualByComparingTo("22");
    assertThat(cancellation.at("/lines/0/subtotal").decimalValue()).isEqualByComparingTo("-20.00");
    assertThat(cancellation.at("/lines/0/vatAmount").decimalValue()).isEqualByComparingTo("-4.40");
    assertThat(cancellation.at("/lines/0/total").decimalValue()).isEqualByComparingTo("-24.40");

    entityManager.flush();
    entityManager.clear();
    JsonNode originalAfterCancellation = objectMapper.readTree(
        mockMvc.perform(apiGet("/receipts/" + originalId))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString());
    assertThat(originalAfterCancellation.get("total").decimalValue())
        .isEqualByComparingTo("24.40");
    assertThat(originalAfterCancellation.at("/lines/0/quantity").decimalValue())
        .isEqualByComparingTo("2");

    JsonNode repeatedBySameKey = objectMapper.readTree(
        mockMvc.perform(apiPost("/receipts/" + originalId + "/cancellation")
                .header("Idempotency-Key", "junit-cancel-receipt-001"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString());
    assertThat(repeatedBySameKey.get("id").asText()).isEqualTo(cancellationId.toString());

    JsonNode repeatedByNewKey = objectMapper.readTree(
        mockMvc.perform(apiPost("/receipts/" + originalId + "/cancellation")
                .header("Idempotency-Key", "junit-cancel-receipt-002"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString());
    assertThat(repeatedByNewKey.get("id").asText()).isEqualTo(cancellationId.toString());

    mockMvc.perform(apiPost("/receipts/" + cancellationId + "/cancellation")
            .header("Idempotency-Key", "junit-cancel-cancellation-001"))
        .andExpect(status().isConflict());

    entityManager.flush();
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM receipt", Integer.class)).isEqualTo(2);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM receipt_line", Integer.class)).isEqualTo(2);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM idempotency_record", Integer.class)).isEqualTo(3);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_event", Integer.class)).isEqualTo(2);
    assertThat(jdbcTemplate.queryForObject(
        "SELECT operation_type FROM idempotency_record WHERE idempotency_key = ?",
        String.class,
        "junit-cancel-receipt-001")).isEqualTo("CANCEL_RECEIPT");
    assertThat(jdbcTemplate.queryForObject(
        "SELECT event_type FROM outbox_event WHERE aggregate_id = ?",
        String.class,
        cancellationId.toString())).isEqualTo("RECEIPT_CANCELLED");
    JsonNode cancelledPayload = readOutboxPayload(cancellationId.toString());
    assertThat(cancelledPayload.get("receiptType").asText()).isEqualTo("CANCELLATION");
    assertThat(cancelledPayload.get("originalReceiptId").asText())
        .isEqualTo(originalId.toString());
    assertThat(cancelledPayload.get("total").decimalValue())
        .isEqualByComparingTo("-24.40");
    assertNoInternalIdempotencyData(cancelledPayload, "junit-cancel-receipt-001");
  }

  private JsonNode readOutboxPayload(String aggregateId) throws Exception {
    String payload =
        jdbcTemplate.queryForObject(
            "SELECT CAST(payload AS VARCHAR) FROM outbox_event WHERE aggregate_id = ?",
            String.class,
            aggregateId);
    return objectMapper.readTree(payload);
  }

  private MockHttpServletRequestBuilder apiPost(String servletPath) {
    return post(API_BASE_PATH + servletPath)
        .contextPath(API_BASE_PATH)
        .servletPath(servletPath);
  }

  private MockHttpServletRequestBuilder apiGet(String servletPath) {
    return get(API_BASE_PATH + servletPath)
        .contextPath(API_BASE_PATH)
        .servletPath(servletPath);
  }

  private void assertNoInternalIdempotencyData(JsonNode payload, String idempotencyKey) {
    assertThat(payload.has("creationIdempotencyRecord")).isFalse();
    assertThat(payload.has("cancellationIdempotencyRecord")).isFalse();
    assertThat(payload.has("idempotencyKey")).isFalse();
    assertThat(payload.has("requestHash")).isFalse();
    assertThat(payload.toString()).doesNotContain(idempotencyKey, "requestHash");
  }
}
