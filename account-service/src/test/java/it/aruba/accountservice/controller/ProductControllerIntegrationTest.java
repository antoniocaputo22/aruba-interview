package it.aruba.accountservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.aruba.accountservice.producer.AccountEventProducer;
import java.net.URI;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaAdmin;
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
class ProductControllerIntegrationTest {

  private static final String API_BASE_PATH = "/account-service/api/v1";
  private static final String PRODUCTS_ENDPOINT = API_BASE_PATH + "/products";
  private static final String PROBLEM_JSON = "application/problem+json";

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private AccountEventProducer accountEventProducer;
  @MockitoBean private KafkaAdmin kafkaAdmin;

  @Test
  void createProductReturnsCreatedProductAndLocation() throws Exception {
    String name = uniqueName();
    MvcResult result =
        mockMvc
            .perform(createProductRequest(name, "A JUnit product"))
            .andExpect(status().isCreated())
            .andReturn();

    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    UUID id = UUID.fromString(response.get("id").asText());
    URI location = URI.create(result.getResponse().getHeader(HttpHeaders.LOCATION));

    assertThat(response.get("name").asText()).isEqualTo(name);
    assertThat(response.get("description").asText()).isEqualTo("A JUnit product");
    assertThat(location.getPath()).isEqualTo(PRODUCTS_ENDPOINT + "/" + id);
  }

  @Test
  void getProductReturnsProductAndNotFoundForUnknownId() throws Exception {
    String name = uniqueName();
    MvcResult created =
        mockMvc
            .perform(createProductRequest(name, "A JUnit product"))
            .andExpect(status().isCreated())
            .andReturn();
    UUID id =
        UUID.fromString(
            objectMapper
                .readTree(created.getResponse().getContentAsString())
                .get("id")
                .asText());

    MvcResult fetched =
        mockMvc
            .perform(
                productRequest(
                    get(PRODUCTS_ENDPOINT + "/" + id).accept(MediaType.APPLICATION_JSON),
                    "/products/" + id))
            .andExpect(status().isOk())
            .andReturn();
    JsonNode response = objectMapper.readTree(fetched.getResponse().getContentAsString());
    assertThat(response.get("id").asText()).isEqualTo(id.toString());
    assertThat(response.get("name").asText()).isEqualTo(name);
    assertThat(response.get("description").asText()).isEqualTo("A JUnit product");

    UUID unknownId = UUID.randomUUID();
    mockMvc
        .perform(
            productRequest(
                get(PRODUCTS_ENDPOINT + "/" + unknownId)
                    .accept(MediaType.valueOf(PROBLEM_JSON)),
                "/products/" + unknownId))
        .andExpect(status().isNotFound());
  }

  @Test
  void listProductsReturnsRequestedPage() throws Exception {
    mockMvc
        .perform(createProductRequest(uniqueName(), "First product"))
        .andExpect(status().isCreated());
    mockMvc
        .perform(createProductRequest(uniqueName(), "Second product"))
        .andExpect(status().isCreated());

    MvcResult result =
        mockMvc
            .perform(
                productRequest(
                    get(PRODUCTS_ENDPOINT)
                        .param("page", "0")
                        .param("size", "1")
                        .accept(MediaType.APPLICATION_JSON),
                    "/products"))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    assertThat(response.get("items").size()).isEqualTo(1);
    assertThat(response.get("page").asInt()).isZero();
    assertThat(response.get("size").asInt()).isEqualTo(1);
    assertThat(response.get("totalElements").asInt()).isGreaterThanOrEqualTo(2);
    assertThat(response.get("totalPages").asInt()).isGreaterThanOrEqualTo(2);
  }

  @Test
  void updateProductReplacesMutableFieldsAndAllowsKeepingItsName() throws Exception {
    String name = uniqueName();
    MvcResult created =
        mockMvc
            .perform(createProductRequest(name, "Original description"))
            .andExpect(status().isCreated())
            .andReturn();
    UUID id =
        UUID.fromString(
            objectMapper
                .readTree(created.getResponse().getContentAsString())
                .get("id")
                .asText());

    MvcResult updated =
        mockMvc
            .perform(
                productRequest(
                    put(PRODUCTS_ENDPOINT + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                            """
                            {"name":"%s","description":"Updated description"}
                            """
                                .formatted(name))
                        .accept(MediaType.APPLICATION_JSON),
                    "/products/" + id))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode response = objectMapper.readTree(updated.getResponse().getContentAsString());
    assertThat(response.get("id").asText()).isEqualTo(id.toString());
    assertThat(response.get("name").asText()).isEqualTo(name);
    assertThat(response.get("description").asText()).isEqualTo("Updated description");
  }

  @Test
  void updateProductReturnsConflictWhenNameBelongsToAnotherProduct() throws Exception {
    String originalName = uniqueName();
    String otherName = uniqueName();
    MvcResult product =
        mockMvc
            .perform(createProductRequest(originalName, "Original product"))
            .andExpect(status().isCreated())
            .andReturn();
    mockMvc
        .perform(createProductRequest(otherName, "Other product"))
        .andExpect(status().isCreated());
    UUID id =
        UUID.fromString(
            objectMapper.readTree(product.getResponse().getContentAsString()).get("id").asText());

    mockMvc
        .perform(
            productRequest(
                put(PRODUCTS_ENDPOINT + "/" + id)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        """
                        {"name":"%s","description":"Conflict"}
                        """
                            .formatted(otherName))
                    .accept(MediaType.valueOf(PROBLEM_JSON)),
                "/products/" + id))
        .andExpect(status().isConflict());
  }

  private String uniqueName() {
    return "IT-PROD-JUNIT-" + UUID.randomUUID();
  }

  private MockHttpServletRequestBuilder createProductRequest(String name, String description) {
    return productRequest(
        post(PRODUCTS_ENDPOINT)
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"name":"%s","description":"%s"}
                """
                    .formatted(name, description)),
        "/products");
  }

  private MockHttpServletRequestBuilder productRequest(
      MockHttpServletRequestBuilder request, String servletPath) {
    return request.contextPath(API_BASE_PATH).servletPath(servletPath);
  }
}
