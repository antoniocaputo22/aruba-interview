package it.aruba.accountservice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class OrganizationControllerIntegrationTest {

  private static final String API_BASE_PATH = "/account-service/api/v1";
  private static final String ORGANIZATIONS_ENDPOINT = API_BASE_PATH + "/organizations";
  private static final String PROBLEM_JSON = "application/problem+json";
  private static final String DUPLICATE_IDENTIFIER = "IT-ORG-JUNIT-DUPLICATE";
  private static final UUID DUPLICATE_ID =
      UUID.fromString("f04f0040-5782-4c79-8b64-52406c1a8b2a");

  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private AccountEventProducer accountEventProducer;
  @MockitoBean private KafkaAdmin kafkaAdmin;

  @Test
  void createOrganizationReturnsCreatedOrganizationAndLocation() throws Exception {
    String identifier = "IT-ORG-JUNIT-" + UUID.randomUUID();
    String legalName = "JUnit Created Organization " + UUID.randomUUID();
    MvcResult result =
        mockMvc
            .perform(
                createOrganizationRequest(
                    """
                    {
                      "identifier": "%s",
                      "legalName": "%s"
                    }
                    """.formatted(identifier, legalName)))
            .andExpect(status().isCreated())
            .andReturn();

    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    UUID id = UUID.fromString(response.get("id").asText());
    URI location = URI.create(result.getResponse().getHeader(HttpHeaders.LOCATION));

    assertThat(response.get("identifier").asText()).isEqualTo(identifier);
    assertThat(response.get("legalName").asText()).isEqualTo(legalName);
    assertThat(response.get("status").asText()).isEqualTo("ACTIVE");
    assertThat(response.get("createdAt").asText()).isNotBlank();
    assertThat(response.get("updatedAt").asText()).isNotBlank();
    assertThat(location.getPath()).isEqualTo(ORGANIZATIONS_ENDPOINT + "/" + id);
  }

  @Test
  void createOrganizationReturnsBadRequestForInvalidRequest() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                createOrganizationRequest(
                    """
                    {
                      "identifier": "%s",
                      "legalName": "Invalid Organization"
                    }
                    """
                        .formatted("x".repeat(256)))
                    .accept(MediaType.valueOf(PROBLEM_JSON))
            )
            .andExpect(status().isBadRequest())
            .andReturn();

    assertProblemResponse(result, 400);
  }

  @Test
  void createOrganizationReturnsConflictForDuplicateIdentifier() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                createOrganizationRequest(
                    """
                    {
                      "identifier": "%s",
                      "legalName": "Another JUnit Organization"
                    }
                    """
                        .formatted(DUPLICATE_IDENTIFIER))
                    .accept(MediaType.valueOf(PROBLEM_JSON))
            )
            .andExpect(status().isConflict())
            .andReturn();

    assertProblemResponse(result, 409);
  }

  @Test
  void createOrganizationAllowsDuplicateLegalName() throws Exception {
    mockMvc
        .perform(
            createOrganizationRequest(
                """
                {
                  "identifier": "IT-ORG-JUNIT-DUPLICATE-NAME-1",
                  "legalName": "Repeated JUnit Legal Name"
                }
                """)
                .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isCreated());

    mockMvc
        .perform(
            createOrganizationRequest(
                """
                {
                  "identifier": "IT-ORG-JUNIT-DUPLICATE-NAME-2",
                  "legalName": "Repeated JUnit Legal Name"
                }
                """)
        .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isCreated());
  }

  @Test
  void getOrganizationReturnsSeededOrganization() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                organizationRequest(
                        get(ORGANIZATIONS_ENDPOINT + "/" + DUPLICATE_ID)
                            .accept(MediaType.APPLICATION_JSON),
                        "/organizations/" + DUPLICATE_ID))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    assertThat(response.get("id").asText()).isEqualTo(DUPLICATE_ID.toString());
    assertThat(response.get("identifier").asText()).isEqualTo(DUPLICATE_IDENTIFIER);
    assertThat(response.get("status").asText()).isEqualTo("ACTIVE");
  }

  @Test
  void getOrganizationReturnsNotFoundProblem() throws Exception {
    UUID unknownId = UUID.randomUUID();
    MvcResult result =
        mockMvc
            .perform(
                organizationRequest(
                    get(ORGANIZATIONS_ENDPOINT + "/" + unknownId)
                        .accept(MediaType.valueOf(PROBLEM_JSON)),
                    "/organizations/" + unknownId))
            .andExpect(status().isNotFound())
            .andReturn();

    assertThat(result.getResponse().getContentType()).startsWith(PROBLEM_JSON);
    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    assertThat(response.get("status").asInt()).isEqualTo(404);
    assertThat(response.get("instance").asText())
        .isEqualTo(ORGANIZATIONS_ENDPOINT + "/" + unknownId);
  }

  @Test
  void listOrganizationsAppliesIdentifierAndStatusFilters() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                organizationRequest(
                    get(ORGANIZATIONS_ENDPOINT)
                        .param("page", "0")
                        .param("size", "20")
                        .param("status", "ACTIVE")
                        .param("identifier", DUPLICATE_IDENTIFIER)
                        .accept(MediaType.APPLICATION_JSON),
                    "/organizations"))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    assertThat(response.get("items").size()).isEqualTo(1);
    assertThat(response.get("items").get(0).get("identifier").asText())
        .isEqualTo(DUPLICATE_IDENTIFIER);
  }

  @Test
  void updateOrganizationStatusIsPersistedAndIdempotent() throws Exception {
    String suspendBody = "{\"status\":\"SUSPENDED\"}";
    MvcResult suspended =
        mockMvc
            .perform(
                organizationRequest(
                    patch(ORGANIZATIONS_ENDPOINT + "/" + DUPLICATE_ID + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(suspendBody)
                        .accept(MediaType.APPLICATION_JSON),
                    "/organizations/" + DUPLICATE_ID + "/status"))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode firstResponse =
        objectMapper.readTree(suspended.getResponse().getContentAsString());
    assertThat(firstResponse.get("status").asText()).isEqualTo("SUSPENDED");
    assertThat(firstResponse.get("updatedAt").asText()).isNotBlank();

    MvcResult repeated =
        mockMvc
            .perform(
                organizationRequest(
                    patch(ORGANIZATIONS_ENDPOINT + "/" + DUPLICATE_ID + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(suspendBody)
                        .accept(MediaType.APPLICATION_JSON),
                    "/organizations/" + DUPLICATE_ID + "/status"))
            .andExpect(status().isOk())
            .andReturn();

    JsonNode repeatedResponse =
        objectMapper.readTree(repeated.getResponse().getContentAsString());
    assertThat(repeatedResponse.get("status").asText()).isEqualTo("SUSPENDED");
  }

  private void assertProblemResponse(MvcResult result, int expectedStatus) throws Exception {
    assertThat(result.getResponse().getContentType()).startsWith(PROBLEM_JSON);
    JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
    assertThat(response.get("type").asText()).isNotBlank();
    assertThat(response.get("title").asText()).isNotBlank();
    assertThat(response.get("status").asInt()).isEqualTo(expectedStatus);
    assertThat(response.get("instance").asText()).isEqualTo(ORGANIZATIONS_ENDPOINT);
    assertThat(response.get("detail").asText()).isNotBlank();
    if (expectedStatus == 400) {
      assertThat(response.get("validationErrors").isArray()).isTrue();
      assertThat(response.get("validationErrors").get(0).get("field").asText())
          .isEqualTo("identifier");
    }
  }

  private MockHttpServletRequestBuilder createOrganizationRequest(String requestBody) {
    return post(ORGANIZATIONS_ENDPOINT)
        .contextPath(API_BASE_PATH)
        .servletPath("/organizations")
        .contentType(MediaType.APPLICATION_JSON)
        .content(requestBody);
  }

  private MockHttpServletRequestBuilder organizationRequest(
      MockHttpServletRequestBuilder request, String servletPath) {
    return request.contextPath(API_BASE_PATH).servletPath(servletPath);
  }
}
