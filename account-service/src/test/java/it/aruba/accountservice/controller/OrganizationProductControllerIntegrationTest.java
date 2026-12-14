package it.aruba.accountservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.aruba.accountservice.entity.OrganizationProduct;
import it.aruba.accountservice.entity.ProductStatus;
import it.aruba.accountservice.producer.AccountEventProducer;
import it.aruba.accountservice.repository.OrganizationProductRepository;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("junit")
@Transactional
class OrganizationProductControllerIntegrationTest {

  private static final String API_BASE_PATH = "/api/v1";
  private static final String ORGANIZATIONS_ENDPOINT = API_BASE_PATH + "/organizations";
  private static final String PRODUCTS_ENDPOINT = API_BASE_PATH + "/products";
  private static final UUID ORGANIZATION_ID =
      UUID.fromString("f04f0040-5782-4c79-8b64-52406c1a8b2a");

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @Autowired private OrganizationProductRepository organizationProductRepository;
  @Autowired private EntityManager entityManager;

  @MockitoBean private AccountEventProducer accountEventProducer;
  @MockitoBean private KafkaAdmin kafkaAdmin;

  @Test
  void enableOrganizationProductCreatesUpdatesAndIsIdempotent() throws Exception {
    UUID productId = createProductAndGetId();
    LocalDate startDate = LocalDate.now();
    LocalDate firstEndDate = startDate.plusDays(30);
    LocalDate updatedEndDate = startDate.plusDays(60);

    JsonNode created =
        readJson(
            enableProduct(productId, startDate, firstEndDate)
                .andExpect(status().isOk())
                .andReturn());

    UUID assignmentId = UUID.fromString(created.get("id").asText());
    assertThat(created.get("organizationId").asText()).isEqualTo(ORGANIZATION_ID.toString());
    assertThat(created.get("productId").asText()).isEqualTo(productId.toString());
    assertThat(created.get("status").asText()).isEqualTo("ENABLED");
    assertThat(created.get("startDate").asText()).isEqualTo(startDate.toString());
    assertThat(created.get("endDate").asText()).isEqualTo(firstEndDate.toString());
    assertThat(organizationProductRepository.findById(assignmentId)).isPresent();

    JsonNode updated =
        readJson(
            enableProduct(productId, startDate, updatedEndDate)
                .andExpect(status().isOk())
                .andReturn());
    JsonNode repeated =
        readJson(
            enableProduct(productId, startDate, updatedEndDate)
                .andExpect(status().isOk())
                .andReturn());

    assertThat(updated.get("id").asText()).isEqualTo(assignmentId.toString());
    assertThat(updated.get("endDate").asText()).isEqualTo(updatedEndDate.toString());
    assertThat(repeated.get("id").asText()).isEqualTo(assignmentId.toString());
    entityManager.clear();
    assertThat(
            organizationProductRepository
                .findByOrganizationIdAndProductId(ORGANIZATION_ID, productId)
                .orElseThrow()
                .getEndDate())
        .isEqualTo(updatedEndDate);
  }

  @Test
  void enableOrganizationProductReturnsBadRequestForInvalidPeriod() throws Exception {
    UUID productId = createProductAndGetId();
    LocalDate startDate = LocalDate.now().plusDays(2);
    LocalDate endDate = startDate;

    enableProduct(productId, startDate, endDate).andExpect(status().isBadRequest());

    assertThat(
            organizationProductRepository.findByOrganizationIdAndProductId(
                ORGANIZATION_ID, productId))
        .isEmpty();
  }

  @Test
  void enableOrganizationProductAcceptsPastValidPeriod() throws Exception {
    UUID productId = createProductAndGetId();
    LocalDate startDate = LocalDate.now().minusDays(30);
    LocalDate endDate = startDate.plusDays(29);

    enableProduct(productId, startDate, endDate).andExpect(status().isOk());
  }

  @Test
  void disableOrganizationProductReturnsNoContentWhenAssignmentDoesNotExist() throws Exception {
    UUID productId = createProductAndGetId();

    disableProduct(productId).andExpect(status().isNoContent());
  }

  @Test
  void enableOrganizationProductReenablesDisabledAssignment() throws Exception {
    UUID productId = createProductAndGetId();
    LocalDate startDate = LocalDate.now();
    LocalDate endDate = startDate.plusDays(30);
    JsonNode created =
        readJson(
            enableProduct(productId, startDate, endDate)
                .andExpect(status().isOk())
                .andReturn());
    UUID assignmentId = UUID.fromString(created.get("id").asText());

    OrganizationProduct disabled =
        organizationProductRepository.findById(assignmentId).orElseThrow();
    disabled.setStatus(ProductStatus.DISABLED);
    organizationProductRepository.saveAndFlush(disabled);

    JsonNode reenabled =
        readJson(
            enableProduct(productId, startDate, endDate)
                .andExpect(status().isOk())
                .andReturn());

    assertThat(reenabled.get("id").asText()).isEqualTo(assignmentId.toString());
    assertThat(reenabled.get("status").asText()).isEqualTo("ENABLED");
    entityManager.clear();
    assertThat(organizationProductRepository.findById(assignmentId).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.ENABLED);
  }

  @Test
  void enableOrganizationProductAcceptsAndPersistsNullEndDateIdempotently() throws Exception {
    UUID productId = createProductAndGetId();
    LocalDate startDate = LocalDate.now();

    JsonNode created =
        readJson(
            enableProduct(productId, startDate, null)
                .andExpect(status().isOk())
                .andReturn());
    JsonNode repeated =
        readJson(
            enableProduct(productId, startDate, null)
                .andExpect(status().isOk())
                .andReturn());

    UUID assignmentId = UUID.fromString(created.get("id").asText());
    assertThat(created.get("endDate").isNull()).isTrue();
    assertThat(repeated.get("id").asText()).isEqualTo(assignmentId.toString());
    assertThat(
            organizationProductRepository
                .findById(assignmentId)
                .orElseThrow()
                .getEndDate())
        .isNull();
  }

  @Test
  void disableOrganizationProductPersistsDisabledStatusAndIsIdempotent() throws Exception {
    UUID productId = createProductAndGetId();
    LocalDate startDate = LocalDate.now();
    LocalDate endDate = startDate.plusDays(30);
    JsonNode created =
        readJson(
            enableProduct(productId, startDate, endDate)
                .andExpect(status().isOk())
                .andReturn());
    UUID assignmentId = UUID.fromString(created.get("id").asText());

    disableProduct(productId).andExpect(status().isNoContent());
    entityManager.clear();
    OrganizationProduct disabled = organizationProductRepository.findById(assignmentId).orElseThrow();
    assertThat(disabled.getStatus()).isEqualTo(ProductStatus.DISABLED);
    assertThat(disabled.getEndDate()).isEqualTo(LocalDate.now());

    disableProduct(productId).andExpect(status().isNoContent());
    entityManager.clear();
    assertThat(organizationProductRepository.findById(assignmentId).orElseThrow().getStatus())
        .isEqualTo(ProductStatus.DISABLED);
  }

  @Test
  void disableOrganizationProductRejectsFutureStartDateWithoutChangingAssignment() throws Exception {
    UUID productId = createProductAndGetId();
    LocalDate startDate = LocalDate.now().plusDays(2);
    LocalDate endDate = startDate.plusDays(30);
    JsonNode created =
        readJson(
            enableProduct(productId, startDate, endDate)
                .andExpect(status().isOk())
                .andReturn());
    UUID assignmentId = UUID.fromString(created.get("id").asText());

    disableProduct(productId).andExpect(status().isConflict());

    entityManager.clear();
    OrganizationProduct unchanged =
        organizationProductRepository.findById(assignmentId).orElseThrow();
    assertThat(unchanged.getStatus()).isEqualTo(ProductStatus.ENABLED);
    assertThat(unchanged.getEndDate()).isEqualTo(endDate);
  }

  @Test
  void listOrganizationProductsAppliesStatusFilterAndMapsAssignments() throws Exception {
    UUID enabledProductId = createProductAndGetId();
    UUID disabledProductId = createProductAndGetId();
    LocalDate startDate = LocalDate.now();
    LocalDate endDate = startDate.plusDays(30);
    enableProduct(enabledProductId, startDate, endDate).andExpect(status().isOk());
    enableProduct(disabledProductId, startDate, endDate).andExpect(status().isOk());
    disableProduct(disabledProductId).andExpect(status().isNoContent());

    MvcResult result =
        mockMvc
            .perform(
                organizationRequest(
                    get(ORGANIZATIONS_ENDPOINT + "/" + ORGANIZATION_ID + "/products")
                        .param("status", "ENABLED")
                        .accept(MediaType.APPLICATION_JSON),
                    "/organizations/" + ORGANIZATION_ID + "/products"))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode response = readJson(result);
    assertThat(response.get("items").size()).isEqualTo(1);
    assertThat(response.get("items").get(0).get("productId").asText())
        .isEqualTo(enabledProductId.toString());
    assertThat(response.get("items").get(0).get("organizationId").asText())
        .isEqualTo(ORGANIZATION_ID.toString());
    assertThat(response.get("items").get(0).get("status").asText()).isEqualTo("ENABLED");
  }

  private UUID createProductAndGetId() throws Exception {
    String productName = "IT-ORG-PRODUCT-" + UUID.randomUUID();
    MvcResult result =
        mockMvc
            .perform(
                productRequest(
                    post(PRODUCTS_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            """
                            {"name":"%s","description":"Integration test product"}
                            """
                                .formatted(productName)),
                    "/products"))
            .andExpect(status().isCreated())
            .andReturn();

    return UUID.fromString(
        objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText());
  }

  private ResultActions enableProduct(UUID productId, LocalDate startDate, LocalDate endDate)
      throws Exception {
    JsonNode request =
        objectMapper
            .createObjectNode()
            .put("startDate", startDate.toString())
            .put("endDate", endDate == null ? null : endDate.toString());
    return mockMvc.perform(
        organizationRequest(
            put(ORGANIZATIONS_ENDPOINT + "/" + ORGANIZATION_ID + "/products/" + productId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .accept(MediaType.APPLICATION_JSON),
            "/organizations/" + ORGANIZATION_ID + "/products/" + productId));
  }

  private ResultActions disableProduct(UUID productId) throws Exception {
    String servletPath = "/organizations/" + ORGANIZATION_ID + "/products/" + productId;
    return mockMvc.perform(
        organizationRequest(
            delete(ORGANIZATIONS_ENDPOINT + "/" + ORGANIZATION_ID + "/products/" + productId)
                .accept(MediaType.valueOf("application/problem+json")),
            servletPath));
  }

  private JsonNode readJson(MvcResult result) throws Exception {
    return objectMapper.readTree(result.getResponse().getContentAsString());
  }

  private MockHttpServletRequestBuilder organizationRequest(
      MockHttpServletRequestBuilder request, String servletPath) {
    return request.contextPath(API_BASE_PATH).servletPath(servletPath);
  }

  private MockHttpServletRequestBuilder productRequest(
      MockHttpServletRequestBuilder request, String servletPath) {
    return request.contextPath(API_BASE_PATH).servletPath(servletPath);
  }
}
