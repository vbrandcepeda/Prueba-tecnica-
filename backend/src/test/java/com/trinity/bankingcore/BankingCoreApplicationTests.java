package com.trinity.bankingcore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.trinity.bankingcore.shared.api.ApiExceptionHandler;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.ApplicationContext;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class BankingCoreApplicationTests {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16.6-alpine")
            .withDatabaseName("banking_core")
            .withUsername("banking_app")
            .withPassword("banking_local_only");

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void clearCustomers() {
        jdbcTemplate.update("delete from banking.accounts");
        jdbcTemplate.update("delete from banking.customers");
    }

    @Test
    void contextLoads() {
        assertTrue(port > 0);
    }

    @Test
    void healthEndpointReportsUpOverHttp() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/actuator/health"))
                .GET()
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient()
                .send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\":\"UP\""));
    }

    @Test
    void flywayAppliesTheFoundationMigrationToPostgreSql() {
        Integer appliedMigrations = jdbcTemplate.queryForObject(
                "select count(*) from banking.flyway_schema_history where success = true",
                Integer.class);

        assertTrue(appliedMigrations >= 1);
        assertEquals("banking", entityManagerFactory.getProperties().get("hibernate.default_schema"));
    }

    @Test
    void registersTheSharedRestErrorAdvice() {
        assertEquals(1, applicationContext.getBeansOfType(ApiExceptionHandler.class).size());
    }

    @Test
    void customerApiSupportsCrudAndGeneratesAuditDates() throws Exception {
        MvcResult created = mockMvc.perform(customerRequest(
                        post("/api/v1/customers"), "123", "Ana Maria", "ana@example.com", "1990-04-14"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andReturn();
        String location = created.getResponse().getHeader("Location");
        String path = URI.create(location).getPath();
        UUID id = UUID.fromString(path.substring(path.lastIndexOf('/') + 1));
        LocalDateTime createdAtBefore = jdbcTemplate.queryForObject(
                "select created_at from banking.customers where id = ?", LocalDateTime.class, id);
        LocalDateTime updatedAtBefore = jdbcTemplate.queryForObject(
                "select updated_at from banking.customers where id = ?", LocalDateTime.class, id);

        mockMvc.perform(get("/api/v1/customers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identificationNumber").value("123"));
        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(customerRequest(
                        put("/api/v1/customers/{id}", id), "123", "Beatriz", "b@example.com", "1990-04-14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstNames").value("Beatriz"))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
        LocalDateTime createdAtAfter = jdbcTemplate.queryForObject(
                "select created_at from banking.customers where id = ?", LocalDateTime.class, id);
        LocalDateTime updatedAtAfter = jdbcTemplate.queryForObject(
                "select updated_at from banking.customers where id = ?", LocalDateTime.class, id);
        assertEquals(createdAtBefore, createdAtAfter);
        assertTrue(updatedAtAfter.isAfter(updatedAtBefore));
        mockMvc.perform(delete("/api/v1/customers/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/customers/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("customer_not_found"));
    }

    @Test
    void rejectsInvalidMinorAndDuplicateCustomersWithProblemDetails() throws Exception {
        mockMvc.perform(customerRequest(
                        post("/api/v1/customers"), "123", "Ana Maria", "invalid-email", "1990-04-14"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("validation_error"));

        mockMvc.perform(customerRequest(
                        post("/api/v1/customers"), "456", "A", "ana@example.com", "1990-04-14"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].field").value("firstNames"));

        String minorBirthDate = LocalDate.now().minusYears(17).toString();
        mockMvc.perform(customerRequest(
                        post("/api/v1/customers"), "123", "Ana Maria", "ana@example.com", minorBirthDate))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].field").value("birthDate"));

        mockMvc.perform(customerRequest(
                        post("/api/v1/customers"), "123", "Ana Maria", "ana@example.com", "1990-04-14"))
                .andExpect(status().isCreated());
        mockMvc.perform(customerRequest(
                        post("/api/v1/customers"), "123", "Beatriz", "b@example.com", "1990-04-14"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("customer_already_exists"));
    }

    @Test
    void databaseEnforcesUniqueIdentificationAndOpenApiListsCustomerEndpoints() throws Exception {
        jdbcTemplate.update(
                """
                insert into banking.customers
                    (id, identification_type, identification_number, first_names, last_name, birth_date, created_at, updated_at)
                values (?, 'CC', '123', 'Ana Maria', 'Lopez', '1990-04-14', now(), now())
                """,
                UUID.randomUUID());

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        insert into banking.customers
                            (id, identification_type, identification_number, first_names, last_name, birth_date, created_at, updated_at)
                        values (?, 'CC', '123', 'Beatriz', 'Perez', '1990-04-14', now(), now())
                        """,
                        UUID.randomUUID()));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString(
                        "/api/v1/customers")));
    }

    @Test
    void accountApiCreatesBothTypesManagesStatesAndProtectsLinkedCustomer() throws Exception {
        UUID customerId = createCustomer("789");

        MvcResult savings = mockMvc.perform(accountRequest(post("/api/v1/accounts"), customerId, "SAVINGS", true))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("53\\d{8}")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(0))
                .andExpect(jsonPath("$.gmfExempt").value(true))
                .andReturn();
        UUID accountId = UUID.fromString(savings.getResponse().getContentAsString().replaceAll(".*\\\"id\\\":\\\"([^\\\"]+).*", "$1"));
        String accountNumber = jdbcTemplate.queryForObject(
                "select account_number from banking.accounts where id = ?", String.class, accountId);
        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        insert into banking.accounts
                            (id, customer_id, account_number, account_type, status, balance, available_balance, gmf_exempt, created_at, updated_at)
                        values (?, ?, ?, 'SAVINGS', 'ACTIVE', 0.00, 0.00, false, now(), now())
                        """,
                        UUID.randomUUID(), customerId, accountNumber));

        mockMvc.perform(accountRequest(post("/api/v1/accounts"), customerId, "CHECKING", false))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("33\\d{8}")))
                .andExpect(jsonPath("$.type").value("CHECKING"));
        mockMvc.perform(get("/api/v1/accounts/customer/{customerId}", customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(put("/api/v1/accounts/{id}", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gmfExempt\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gmfExempt").value(false));
        mockMvc.perform(post("/api/v1/accounts/{id}/inactivate", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        mockMvc.perform(post("/api/v1/accounts/{id}/activate", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(delete("/api/v1/customers/{id}", customerId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("customer_has_accounts"));
    }

    @Test
    void accountApiRejectsMissingCustomerAndCancellationWithBalanceThenAllowsZeroBalance() throws Exception {
        mockMvc.perform(accountRequest(post("/api/v1/accounts"), UUID.randomUUID(), "SAVINGS", false))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("customer_not_found"));

        UUID customerId = createCustomer("790");
        MvcResult created = mockMvc.perform(accountRequest(post("/api/v1/accounts"), customerId, "SAVINGS", false))
                .andExpect(status().isCreated())
                .andReturn();
        UUID accountId = UUID.fromString(created.getResponse().getContentAsString().replaceAll(".*\\\"id\\\":\\\"([^\\\"]+).*", "$1"));
        jdbcTemplate.update("update banking.accounts set balance = 5.00, available_balance = 5.00 where id = ?", accountId);
        mockMvc.perform(post("/api/v1/accounts/{id}/cancel", accountId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("account_state_conflict"));
        jdbcTemplate.update("update banking.accounts set balance = 0.00, available_balance = 0.00 where id = ?", accountId);
        mockMvc.perform(post("/api/v1/accounts/{id}/cancel", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mockMvc.perform(post("/api/v1/accounts/{id}/activate", accountId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("account_state_conflict"));
    }

    private UUID createCustomer(String number) throws Exception {
        MvcResult result = mockMvc.perform(customerRequest(
                        post("/api/v1/customers"), number, "Ana Maria", "ana" + number + "@example.com", "1990-04-14"))
                .andExpect(status().isCreated())
                .andReturn();
        String location = result.getResponse().getHeader("Location");
        return UUID.fromString(URI.create(location).getPath().replaceFirst(".*/", ""));
    }

    private MockHttpServletRequestBuilder accountRequest(
            MockHttpServletRequestBuilder request, UUID customerId, String type, boolean gmfExempt) {
        return request.contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "customerId": "%s",
                          "type": "%s",
                          "gmfExempt": %s
                        }
                        """.formatted(customerId, type, gmfExempt));
    }

    private MockHttpServletRequestBuilder customerRequest(
            MockHttpServletRequestBuilder request, String number, String firstNames, String email, String birthDate) {
        return request.contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "identificationType": "CC",
                          "identificationNumber": "%s",
                          "firstNames": "%s",
                          "lastName": "Lopez",
                          "email": "%s",
                          "birthDate": "%s"
                        }
                        """.formatted(number, firstNames, email, birthDate));
    }
}
