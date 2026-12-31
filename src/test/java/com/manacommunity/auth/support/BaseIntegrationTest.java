package com.manacommunity.auth.support;

import com.manacommunity.auth.kyc.storage.FileStorageService;
import com.manacommunity.common.email.EmailService;
import com.manacommunity.common.transaction.TransactionClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.client.reactive.JdkClientHttpConnector;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.thymeleaf.ITemplateEngine;

/**
 * Base class for full-stack integration tests.
 *
 * - Starts a real PostgreSQL container (shared across all subclasses via static)
 * - Boots the full Spring context on a random port
 *
 * Run integration tests separately:
 *   mvn failsafe:integration-test  (or -Dgroups=integration)
 *
 * These tests are tagged @Tag("integration") and excluded from the
 * default Surefire run.
 */
@Tag("integration")
@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
        "spring.main.web-application-type=servlet",
        "spring.main.allow-bean-definition-overriding=true",
        "spring.jpa.hibernate.ddl-auto=update",
        "mana.kyc.id-pepper=test-kyc-pepper"
    }
)
public abstract class BaseIntegrationTest {

    @MockitoBean
    private EmailService emailService;

    @MockitoBean
    private ITemplateEngine templateEngine;

    @MockitoBean
    private FileStorageService fileStorageService;

    @MockitoBean
    private TransactionClient transactionClient;

    @SuppressWarnings("resource")
    @Container
    static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test")
            .withReuse(true);

    @DynamicPropertySource
    static void overrideDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",     POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.properties.hibernate.default_schema", () -> "manacommunity");
        // Create the schema before Hibernate runs
        registry.add("spring.sql.init.mode", () -> "always");
        registry.add("spring.sql.init.schema-locations", () -> "classpath:sql/init-schema.sql");
    }

    @LocalServerPort
    private int port;

    protected WebTestClient webTestClient;

    @BeforeEach
    void initWebTestClient() {
        this.webTestClient = WebTestClient.bindToServer(new JdkClientHttpConnector())
                .baseUrl("http://localhost:" + port)
                .build();
    }
}
