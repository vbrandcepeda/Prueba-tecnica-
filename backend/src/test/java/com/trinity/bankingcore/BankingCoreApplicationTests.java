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
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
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
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class BankingCoreApplicationTests {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16.16-alpine")
            .withDatabaseName("banking_core")
            .withUsername("trinity_admin")
            .withPassword("trinity_admin_local_only")
            .withInitScript("create-banking-app-role.sql");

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

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WebApplicationContext webApplicationContext;

    private JdbcTemplate adminJdbcTemplate;

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> "banking_runtime");
        registry.add("spring.datasource.password", () -> "banking_runtime_test_only");
        registry.add("spring.flyway.user", () -> "banking_migrator");
        registry.add("spring.flyway.password", () -> "banking_migrator_test_only");
        registry.add("trinity.security.operator.username", () -> "trinity.operator");
        registry.add("trinity.security.operator.password", () -> "test-operator-password-only");
    }

    @BeforeEach
    void prepareDatabaseAndAuthenticatedMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .defaultRequest(get("/")
                        .with(user("trinity.operator").roles("OPERATOR"))
                        .with(csrf()))
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        DriverManagerDataSource adminDataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), "trinity_admin", "trinity_admin_local_only");
        adminJdbcTemplate = new JdbcTemplate(adminDataSource);
        adminJdbcTemplate.execute(
                "truncate banking.financial_movements, banking.financial_operations, "
                        + "banking.accounts, banking.customers cascade");
    }

    @Test
    void contextLoads() {
        assertTrue(port > 0);
    }

    @Test
    void applicationDatabaseRoleHasNoClusterOrDatabaseOwnerPrivileges() {
        Boolean elevated = jdbcTemplate.queryForObject(
                "select r.rolsuper or r.rolcreatedb or r.rolcreaterole or r.rolreplication "
                        + "or d.datdba = r.oid "
                        + "from pg_roles r join pg_database d on d.datname = current_database() "
                        + "where r.rolname = current_user",
                Boolean.class);

        assertEquals(Boolean.FALSE, elevated);

        Boolean hasRoleMembership = jdbcTemplate.queryForObject(
                "select exists (select 1 from pg_auth_members "
                        + "where member = (select oid from pg_roles where rolname = current_user))",
                Boolean.class);

        assertEquals(Boolean.FALSE, hasRoleMembership);

        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                "select has_database_privilege(current_user, current_database(), 'CREATE')",
                Boolean.class));
        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                "select has_schema_privilege(current_user, 'banking', 'CREATE')",
                Boolean.class));
        assertEquals("banking_migrator", jdbcTemplate.queryForObject(
                "select pg_get_userbyid(nspowner) from pg_namespace where nspname = 'banking'",
                String.class));
        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                "select has_table_privilege(current_user, 'banking.financial_operations', 'INSERT')",
                Boolean.class));
        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                "select has_table_privilege(current_user, 'banking.financial_operations', 'UPDATE')",
                Boolean.class));
        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                "select has_table_privilege(current_user, 'banking.financial_movements', 'DELETE')",
                Boolean.class));
        assertEquals(Boolean.FALSE, jdbcTemplate.queryForObject(
                "select has_table_privilege(current_user, 'banking.flyway_schema_history', 'INSERT')",
                Boolean.class));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.execute("create schema denied_runtime_schema"));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.execute("create role denied_runtime_role"));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update("update banking.financial_operations set status = 'TAMPERED'"));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update("delete from banking.financial_movements"));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update("insert into banking.flyway_schema_history "
                        + "(installed_rank, version, description, type, script, checksum, installed_by, "
                        + "execution_time, success) values (999, '999', 'test', 'SQL', 'test.sql', 0, "
                        + "'banking_runtime', 0, true)"));
    }

    @Test
    void rejectsAnonymousAndWrongRoleRequestsAndEnforcesCsrf() throws Exception {
        mockMvc.perform(get("/api/v1/customers").with(anonymous()))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health").with(anonymous()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/api/v1/customers").with(user("read-only").roles("VIEWER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/customers")
                        .with(user("integration-operator").roles("OPERATOR"))
                        .with(csrf().useInvalidToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identificationType\":\"CC\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatesOperatorCreatesSessionAndAllowsLogout() throws Exception {
        MockMvc unauthenticatedMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
        unauthenticatedMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"trinity.operator\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("invalid_credentials"));

        MvcResult login = unauthenticatedMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"trinity.operator\","
                                + "\"password\":\"test-operator-password-only\"}"))
                .andExpect(status().isNoContent())
                .andReturn();

        org.springframework.mock.web.MockHttpSession session =
                (org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false);
        assertTrue(session != null);
        unauthenticatedMvc.perform(get("/api/auth/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("trinity.operator"));

        unauthenticatedMvc.perform(post("/api/auth/logout").with(csrf()).session(session))
                .andExpect(status().isNoContent());
        unauthenticatedMvc.perform(get("/api/auth/session").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void financialOperationsAreImmutableAndRecordTheAuthenticatedOperator() throws Exception {
        UUID customerId = createCustomer("801");
        UUID accountId = createAccount(customerId, "SAVINGS");
        MvcResult created = mockMvc.perform(post("/api/v1/transactions/deposits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"" + accountId
                                + "\",\"amount\":\"10.00\",\"idempotencyKey\":\"actor-audit\"}"))
                .andExpect(status().isOk())
                .andReturn();
        UUID operationId = UUID.fromString(
                objectMapper.readTree(created.getResponse().getContentAsString()).get("id").stringValue());
        assertEquals("trinity.operator", jdbcTemplate.queryForObject(
                "select initiated_by from banking.financial_operations where id = ?",
                String.class, operationId));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "update banking.financial_operations set amount = 999 where id = ?", operationId));
        assertThrows(org.springframework.dao.DataAccessException.class,
                () -> jdbcTemplate.update(
                        "delete from banking.financial_operations where id = ?", operationId));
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
    void customerSearchFiltersAndClampsPageParameters() throws Exception {
        createCustomer("813");
        createCustomer("814");

        mockMvc.perform(get("/api/v1/customers/search").param("query", "ana").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content.length()").value(1));
        mockMvc.perform(get("/api/v1/customers/search").param("query", "ANA").param("page", "-1").param("size", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1));
        mockMvc.perform(get("/api/v1/customers/search").param("query", "missing").param("page", "5").param("size", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100))
                .andExpect(jsonPath("$.content.length()").value(0));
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
                        "/api/v1/customers")))
                .andExpect(MockMvcResultMatchers.content().string(org.hamcrest.Matchers.containsString(
                        "\"operatorSession\":[],\"csrfToken\":[]")));
    }

    @Test
    void accountApiCreatesBothTypesManagesStatesAndProtectsLinkedCustomer() throws Exception {
        UUID customerId = createCustomer("789");

        MvcResult savings = mockMvc.perform(accountRequest(post("/api/v1/accounts"), customerId, "SAVINGS", true))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.matchesPattern("53\\d{8}")))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value("0.00"))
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

    @Test
    void transactionsPreserveBalancesAndCorrelateDebitAndCreditMovements() throws Exception {
        UUID customerId = createCustomer("801");
        UUID accountA = createAccount(customerId, "SAVINGS");
        UUID accountB = createAccount(customerId, "SAVINGS");

        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), accountA, null, "1000.00", "deposit-a"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.movements[0].type").value("CREDIT"));

        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/transfers"), accountA, accountB, "300.00", "transfer-ab"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.movements.length()").value(2))
                .andExpect(jsonPath("$.movements[0].type").value("DEBIT"))
                .andExpect(jsonPath("$.movements[1].type").value("CREDIT"));

        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/withdrawals"), accountB, null, "100.00", "withdraw-b"))
                .andExpect(status().isOk());

        BigDecimal balanceA = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountA);
        BigDecimal balanceB = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountB);
        assertEquals(0, new BigDecimal("700.00").compareTo(balanceA));
        assertEquals(0, new BigDecimal("200.00").compareTo(balanceB));
        assertEquals(0, new BigDecimal("900.00").compareTo(balanceA.add(balanceB)));

        Integer debitCount = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_movements where movement_type = 'DEBIT'",
                Integer.class);
        Integer creditCount = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_movements where movement_type = 'CREDIT'",
                Integer.class);
        assertEquals(2, debitCount);
        assertEquals(2, creditCount);
    }

    @Test
    void transactionRulesRejectInsufficientFundsAndRepeatIdempotentOperations() throws Exception {
        UUID customerId = createCustomer("802");
        UUID accountId = createAccount(customerId, "SAVINGS");

        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/withdrawals"), accountId, null, "1.00", "withdraw-empty"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("account_state_conflict"));

        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), accountId, null, "125.25", "deposit-idempotent"))
                .andExpect(status().isOk());
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), accountId, null, "125.25", "deposit-idempotent"))
                .andExpect(status().isOk());

        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        Integer operations = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations where idempotency_key = 'deposit-idempotent'",
                Integer.class);
        assertEquals(0, new BigDecimal("125.25").compareTo(balance));
        assertEquals(1, operations);
    }

    @Test
    void reusingIdempotencyKeyWithDifferentDataReturnsConflict() throws Exception {
        UUID customerId = createCustomer("805");
        UUID accountId = createAccount(customerId, "SAVINGS");

        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), accountId, null, "125.25", "shared-key"))
                .andExpect(status().isOk());
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), accountId, null, "125.26", "shared-key"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("idempotency_conflict"));

        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        assertEquals(0, new BigDecimal("125.25").compareTo(balance));
    }

    @Test
    void failedTransferRollsBackSourceDebitAndNeverCreatesMovements() throws Exception {
        UUID customerId = createCustomer("803");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), accountId, null, "100.00", "deposit-rollback"))
                .andExpect(status().isOk());

        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/transfers"), accountId,
                        UUID.randomUUID(), "25.00", "transfer-missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("account_not_found"));

        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        Integer movements = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_movements", Integer.class);
        Integer operations = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations where idempotency_key = 'transfer-missing'",
                Integer.class);
        assertEquals(0, new BigDecimal("100.00").compareTo(balance));
        assertEquals(1, movements);
        assertEquals(0, operations);
    }

    @Test
    void controlledDatabaseFailureAfterSourceDebitRollsBackBothBalances() throws Exception {
        UUID customerId = createCustomer("806");
        UUID sourceId = createAccount(customerId, "SAVINGS");
        UUID destinationId = createAccount(customerId, "CHECKING");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), sourceId, null, "100.00", "deposit-before-trigger"))
                .andExpect(status().isOk());

        adminJdbcTemplate.execute("""
                CREATE OR REPLACE FUNCTION banking.test_fail_destination_update()
                RETURNS trigger AS $$
                BEGIN
                    IF NEW.id = '%s'::uuid THEN
                        RAISE EXCEPTION 'forced destination update failure';
                    END IF;
                    RETURN NEW;
                END;
                $$ LANGUAGE plpgsql
                """.formatted(destinationId));
        adminJdbcTemplate.execute("""
                CREATE TRIGGER test_force_destination_update
                BEFORE UPDATE ON banking.accounts
                FOR EACH ROW EXECUTE FUNCTION banking.test_fail_destination_update()
                """);
        try {
            mockMvc.perform(transactionRequest(
                            post("/api/v1/transactions/transfers"), sourceId,
                            destinationId, "25.00", "transfer-trigger-rollback"))
                    .andExpect(status().isConflict());
        } finally {
            adminJdbcTemplate.execute("DROP TRIGGER IF EXISTS test_force_destination_update ON banking.accounts");
            adminJdbcTemplate.execute("DROP FUNCTION IF EXISTS banking.test_fail_destination_update()");
        }

        BigDecimal sourceBalance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, sourceId);
        BigDecimal destinationBalance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, destinationId);
        assertEquals(0, new BigDecimal("100.00").compareTo(sourceBalance));
        assertEquals(0, BigDecimal.ZERO.compareTo(destinationBalance));
    }

    @Test
    void simultaneousIdempotentRequestsPersistOneOperationAndOneEffect() throws Exception {
        UUID customerId = createCustomer("807");
        UUID accountId = createAccount(customerId, "SAVINGS");
        int successCount = 0;
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Integer>> results = new ArrayList<>();
            try {
                for (int i = 0; i < 2; i++) {
                    results.add(executor.submit(() -> {
                        start.await();
                        return mockMvc.perform(transactionRequest(
                                        post("/api/v1/transactions/deposits"),
                                        accountId, null, "42.25", "simultaneous-key"))
                                .andReturn().getResponse().getStatus();
                    }));
                }
                start.countDown();
                for (Future<Integer> result : results) {
                    if (result.get() == 200) {
                        successCount++;
                    }
                }
            } finally {
                start.countDown();
            }
        }
        assertEquals(2, successCount);
        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        Integer operations = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations where idempotency_key = 'simultaneous-key'",
                Integer.class);
        assertEquals(0, new BigDecimal("42.25").compareTo(balance));
        assertEquals(1, operations);
    }

    @Test
    void cancellationConcurrentWithDepositHasNoLostBalanceOrPartialOperation() throws Exception {
        UUID customerId = createCustomer("808");
        UUID accountId = createAccount(customerId, "SAVINGS");
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch start = new CountDownLatch(1);
            try {
                Future<Integer> deposit = executor.submit(() -> {
                    start.await();
                    return mockMvc.perform(transactionRequest(
                                    post("/api/v1/transactions/deposits"),
                                    accountId, null, "100.00", "deposit-vs-cancel"))
                            .andReturn().getResponse().getStatus();
                });
                Future<Integer> cancel = executor.submit(() -> {
                    start.await();
                    return mockMvc.perform(post("/api/v1/accounts/{id}/cancel", accountId))
                            .andReturn().getResponse().getStatus();
                });
                start.countDown();
                deposit.get();
                cancel.get();
            } finally {
                start.countDown();
            }
        }

        String status = jdbcTemplate.queryForObject(
                "select status from banking.accounts where id = ?", String.class, accountId);
        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        Integer movements = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_movements", Integer.class);
        assertTrue(
                ("CANCELLED".equals(status) && new BigDecimal("0.00").compareTo(balance) == 0)
                        || ("ACTIVE".equals(status) && new BigDecimal("100.00").compareTo(balance) == 0));
        assertTrue(movements == 0 || movements == 1);
    }

    @Test
    void accountStatementReturnsOpeningClosingAndMovementData() throws Exception {
        UUID customerId = createCustomer("809");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"),
                        accountId, null, "125.25", "statement-deposit"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/transactions/accounts/{accountId}/statement", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(accountId.toString()))
                .andExpect(jsonPath("$.openingBalance").value("0.00"))
                .andExpect(jsonPath("$.closingBalance").value("125.25"))
                .andExpect(jsonPath("$.movements.length()").value(1));
    }

    @Test
    void transactionReadApiListsOperationsMovementsAndSupportsStatementPeriodBounds() throws Exception {
        UUID customerId = createCustomer("815");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"),
                        accountId, null, "50.00", "read-api-deposit"))
                .andExpect(status().isOk());
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/withdrawals"),
                        accountId, null, "20.00", "read-api-withdrawal"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        UUID depositId = jdbcTemplate.queryForObject(
                "select id from banking.financial_operations where idempotency_key = 'read-api-deposit'",
                UUID.class);
        mockMvc.perform(get("/api/v1/transactions/{operationId}", depositId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(depositId.toString()))
                .andExpect(jsonPath("$.movements.length()").value(1));
        mockMvc.perform(get("/api/v1/transactions/{operationId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("transaction_not_found"));
        mockMvc.perform(get("/api/v1/transactions/accounts/{accountId}/movements", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/v1/transactions/accounts/{accountId}/statement", accountId)
                        .param("from", "2020-01-01T00:00:00")
                        .param("to", "2030-01-01T00:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openingBalance").value("0.00"))
                .andExpect(jsonPath("$.closingBalance").value("30.00"))
                .andExpect(jsonPath("$.movements.length()").value(2));
        mockMvc.perform(get("/api/v1/transactions/accounts/{accountId}/statement", accountId)
                        .param("from", "2020-01-01T00:00:00"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/transactions/accounts/{accountId}/statement", accountId)
                        .param("to", "2030-01-01T00:00:00"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/transactions/accounts/{accountId}/statement", accountId)
                        .param("from", "2030-01-01T00:00:00")
                        .param("to", "2020-01-01T00:00:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reversalCreatesCompensationWithoutDeletingOriginalOperation() throws Exception {
        UUID customerId = createCustomer("810");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"),
                        accountId, null, "125.25", "original-for-reversal"))
                .andExpect(status().isOk());
        UUID operationId = jdbcTemplate.queryForObject(
                "select id from banking.financial_operations where idempotency_key = 'original-for-reversal'",
                UUID.class);

        mockMvc.perform(post("/api/v1/transactions/{operationId}/reverse", operationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idempotencyKey":"reversal-12525","reason":"Customer requested reversal"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.correctionOfOperationId").value(operationId.toString()))
                .andExpect(jsonPath("$.correctionReason").value("Customer requested reversal"));

        mockMvc.perform(post("/api/v1/transactions/{operationId}/reverse", operationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idempotencyKey":"reversal-12525","reason":"Customer requested reversal"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/transactions/{operationId}/reverse", operationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idempotencyKey":"reversal-duplicate","reason":"Second reversal"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("transaction_state_conflict"));

        mockMvc.perform(get("/api/v1/transactions/{operationId}", operationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value("125.25"))
                .andExpect(jsonPath("$.movements.length()").value(1));

        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        Integer operations = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations", Integer.class);
        assertEquals(0, new BigDecimal("0.00").compareTo(balance));
        assertEquals(2, operations);
    }

    @Test
    void correctionLinksCompensationAndReplacementAndRetriesWithoutChangingOriginal() throws Exception {
        UUID customerId = createCustomer("811");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"),
                        accountId, null, "125.25", "original-for-correction"))
                .andExpect(status().isOk());
        UUID originalId = jdbcTemplate.queryForObject(
                "select id from banking.financial_operations where idempotency_key = 'original-for-correction'",
                UUID.class);
        var correction = correctionRequest(
                originalId, accountId, null, "150.00", "correction-12525", "Corrected amount");

        MvcResult first = mockMvc.perform(correction)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalOperationId").value(originalId.toString()))
                .andExpect(jsonPath("$.reason").value("Corrected amount"))
                .andExpect(jsonPath("$.compensation.type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$.compensation.correctionOfOperationId").value(originalId.toString()))
                .andExpect(jsonPath("$.replacement.type").value("DEPOSIT"))
                .andExpect(jsonPath("$.replacement.replacementForOperationId").value(originalId.toString()))
                .andExpect(jsonPath("$.replacement.amount").value("150.00"))
                .andReturn();
        String compensationId = first.getResponse().getContentAsString()
                .replaceAll(".*\\\"compensation\\\":\\{\\\"id\\\":\\\"([^\\\"]+).*", "$1");
        mockMvc.perform(correctionRequest(
                        originalId, accountId, null, "150.00", "correction-12525", "Corrected amount"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.compensation.id").value(compensationId));

        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        BigDecimal originalAmount = jdbcTemplate.queryForObject(
                "select amount from banking.financial_operations where id = ?", BigDecimal.class, originalId);
        Integer operationCount = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations", Integer.class);
        Integer movementCount = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_movements", Integer.class);
        assertEquals(0, new BigDecimal("150.00").compareTo(balance));
        assertEquals(0, new BigDecimal("125.25").compareTo(originalAmount));
        assertEquals(3, operationCount);
        assertEquals(3, movementCount);
    }

    @Test
    void correctionRejectsInsufficientCompensationFundsWithoutPartialWrites() throws Exception {
        UUID customerId = createCustomer("812");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"),
                        accountId, null, "100.00", "spent-correction-deposit"))
                .andExpect(status().isOk());
        UUID originalId = jdbcTemplate.queryForObject(
                "select id from banking.financial_operations where idempotency_key = 'spent-correction-deposit'",
                UUID.class);
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/withdrawals"),
                        accountId, null, "100.00", "spent-correction-withdrawal"))
                .andExpect(status().isOk());

        mockMvc.perform(correctionRequest(
                        originalId, accountId, null, "90.00", "correction-insufficient", "Correct amount"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("account_state_conflict"));

        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        Integer operations = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations", Integer.class);
        Integer corrections = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations where correction_of_operation_id is not null",
                Integer.class);
        assertEquals(0, BigDecimal.ZERO.compareTo(balance));
        assertEquals(2, operations);
        assertEquals(0, corrections);
    }

    @Test
    void simultaneousCorrectionsCannotCompensateTheSameOperationTwice() throws Exception {
        UUID customerId = createCustomer("813");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"),
                        accountId, null, "100.00", "concurrent-correction-deposit"))
                .andExpect(status().isOk());
        UUID originalId = jdbcTemplate.queryForObject(
                "select id from banking.financial_operations where idempotency_key = 'concurrent-correction-deposit'",
                UUID.class);

        List<Integer> statuses;
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch start = new CountDownLatch(1);
            try {
                Future<Integer> first = executor.submit(() -> {
                    start.await();
                    return mockMvc.perform(correctionRequest(
                                    originalId, accountId, null, "90.00", "concurrent-correction-a", "Correct amount"))
                            .andReturn().getResponse().getStatus();
                });
                Future<Integer> second = executor.submit(() -> {
                    start.await();
                    return mockMvc.perform(correctionRequest(
                                    originalId, accountId, null, "80.00", "concurrent-correction-b", "Correct amount"))
                            .andReturn().getResponse().getStatus();
                });
                start.countDown();
                statuses = List.of(first.get(), second.get());
            } finally {
                start.countDown();
            }
        }

        assertEquals(1, statuses.stream().filter(statusCode -> statusCode == 200).count());
        assertEquals(1, statuses.stream().filter(statusCode -> statusCode == 409).count());
        Integer operationCount = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations", Integer.class);
        Integer compensationCount = jdbcTemplate.queryForObject(
                "select count(*) from banking.financial_operations where correction_of_operation_id = ?",
                Integer.class, originalId);
        assertEquals(3, operationCount);
        assertEquals(1, compensationCount);
    }

    @Test
    void concurrentWithdrawalsSerializeAndNeverMakeSavingsNegative() throws Exception {
        UUID customerId = createCustomer("804");
        UUID accountId = createAccount(customerId, "SAVINGS");
        mockMvc.perform(transactionRequest(
                        post("/api/v1/transactions/deposits"), accountId, null, "1000.00", "deposit-concurrency"))
                .andExpect(status().isOk());

        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        try (ExecutorService executor = Executors.newFixedThreadPool(12)) {
            CountDownLatch ready = new CountDownLatch(12);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<?>> futures = new ArrayList<>();
            try {
                for (int i = 0; i < 12; i++) {
                    int attempt = i;
                    futures.add(executor.submit(() -> {
                        ready.countDown();
                        try {
                            start.await();
                            var response = mockMvc.perform(transactionRequest(
                                            post("/api/v1/transactions/withdrawals"),
                                            accountId, null, "100.00", "concurrent-" + attempt))
                                    .andReturn();
                            if (response.getResponse().getStatus() == 200) {
                                successes.incrementAndGet();
                            } else if (response.getResponse().getStatus() == 409) {
                                conflicts.incrementAndGet();
                            }
                        } catch (Exception exception) {
                            throw new RuntimeException(exception);
                        }
                    }));
                }
                ready.await();
                start.countDown();
                for (Future<?> future : futures) {
                    future.get();
                }
            } finally {
                start.countDown();
            }
        }

        BigDecimal balance = jdbcTemplate.queryForObject(
                "select balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        BigDecimal available = jdbcTemplate.queryForObject(
                "select available_balance from banking.accounts where id = ?", BigDecimal.class, accountId);
        assertEquals(10, successes.get());
        assertEquals(2, conflicts.get());
        assertEquals(0, BigDecimal.ZERO.compareTo(balance));
        assertEquals(0, BigDecimal.ZERO.compareTo(available));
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

    private UUID createAccount(UUID customerId, String type) throws Exception {
        MvcResult result = mockMvc.perform(accountRequest(post("/api/v1/accounts"), customerId, type, false))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(URI.create(result.getResponse().getHeader("Location")).getPath().replaceFirst(".*/", ""));
    }

    private MockHttpServletRequestBuilder transactionRequest(
            MockHttpServletRequestBuilder request,
            UUID accountId,
            UUID destinationAccountId,
            String amount,
            String idempotencyKey) {
        return request.contentType(MediaType.APPLICATION_JSON)
                .content(destinationAccountId == null
                        ? """
                        {
                          "accountId": "%s",
                          "amount": %s,
                          "idempotencyKey": "%s"
                        }
                        """.formatted(accountId, amount, idempotencyKey)
                        : """
                        {
                          "sourceAccountId": "%s",
                          "destinationAccountId": "%s",
                          "amount": %s,
                          "idempotencyKey": "%s"
                        }
                        """.formatted(accountId, destinationAccountId, amount, idempotencyKey));
    }

    private MockHttpServletRequestBuilder correctionRequest(
            UUID operationId,
            UUID sourceAccountId,
            UUID destinationAccountId,
            String amount,
            String idempotencyKey,
            String reason) {
        String destination = destinationAccountId == null ? "null" : "\"" + destinationAccountId + "\"";
        return post("/api/v1/transactions/{operationId}/corrections", operationId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "sourceAccountId": "%s",
                          "destinationAccountId": %s,
                          "amount": %s,
                          "reason": "%s",
                          "idempotencyKey": "%s"
                        }
                        """.formatted(sourceAccountId, destination, amount, reason, idempotencyKey));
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
