package com.eventease;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;

import java.io.IOException;

/**
 * Base class for integration tests backed by a real PostgreSQL instance.
 * Uses Testcontainers when Docker is available, and falls back to Zonky Embedded Postgres
 * (real PostgreSQL binaries) when Docker is unavailable so concurrency and constraint tests
 * always run against genuine PostgreSQL.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class PostgresIntegrationTestBase {

    private static final String JDBC_URL;
    private static final String DB_USER;
    private static final String DB_PASS;

    static {
        if (isDockerAvailable()) {
            PostgreSQLContainer<?> container = new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("eventease_test")
                    .withUsername("eventease")
                    .withPassword("eventease_test");
            container.start();
            JDBC_URL = container.getJdbcUrl();
            DB_USER = container.getUsername();
            DB_PASS = container.getPassword();
        } else {
            try {
                EmbeddedPostgres pg = EmbeddedPostgres.builder().start();
                JDBC_URL = pg.getJdbcUrl("postgres", "postgres");
                DB_USER = "postgres";
                DB_PASS = "postgres";
            } catch (IOException e) {
                throw new IllegalStateException("Failed to start embedded PostgreSQL for tests", e);
            }
        }
    }

    private static boolean isDockerAvailable() {
        try {
            return DockerClientFactory.instance().isDockerAvailable();
        } catch (Throwable t) {
            return false;
        }
    }

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> JDBC_URL);
        registry.add("spring.datasource.username", () -> DB_USER);
        registry.add("spring.datasource.password", () -> DB_PASS);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }
}
