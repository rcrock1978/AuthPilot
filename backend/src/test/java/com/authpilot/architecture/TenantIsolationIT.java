package com.authpilot.architecture;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Asserts that cross-tenant reads are blocked at the DB layer by the RLS
 * policies installed in V2__rls_policies.sql.
 *
 * Constitution Principle IV: "Multi-tenant isolation MUST use row-level security
 * with a tenant key on every table." SC-008: "Tenant data isolation is verified
 * by automated tests in CI with zero violations permitted."
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class TenantIsolationIT {

    @Container
    static PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("pgvector/pgvector:pg16")
        .withDatabaseName("authpilot")
        .withUsername("authpilot")
        .withPassword("authpilot");

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @WithMockUser
    void cross_tenant_read_returns_zero_rows() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();

        jdbc.update("INSERT INTO tenant(id, name, external_id) VALUES (?, ?, ?)",
            tenantA, "Tenant A", "ext-a-" + tenantA);
        jdbc.update("INSERT INTO tenant(id, name, external_id) VALUES (?, ?, ?)",
            tenantB, "Tenant B", "ext-b-" + tenantB);

        // Seed an audit row in each tenant.
        jdbc.update("INSERT INTO audit_event(tenant_id, action, subject_type, subject_id, row_hash) VALUES (?, 'pa.created', 'prior_auth', gen_random_uuid(), 'h1')", tenantA);
        jdbc.update("INSERT INTO audit_event(tenant_id, action, subject_type, subject_id, row_hash) VALUES (?, 'pa.created', 'prior_auth', gen_random_uuid(), 'h2')", tenantB);

        // Set session to tenantA; expect exactly one row back.
        jdbc.execute("SET app.current_tenant = '" + tenantA + "'");
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT action, row_hash FROM audit_event");
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("row_hash")).isEqualTo("h1");

        // Switch to tenantB; expect only the B row.
        jdbc.execute("SET app.current_tenant = '" + tenantB + "'");
        rows = jdbc.queryForList("SELECT action, row_hash FROM audit_event");
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("row_hash")).isEqualTo("h2");
    }

    @Test
    void audit_event_is_append_only() {
        UUID tenant = UUID.randomUUID();
        jdbc.update("INSERT INTO tenant(id, name, external_id) VALUES (?, 'T', ?)", tenant, "ext-" + tenant);
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO audit_event(id, tenant_id, action, subject_type, subject_id, row_hash) VALUES (?, ?, 'pa.created', 'prior_auth', gen_random_uuid(), 'h')", id, tenant);

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> jdbc.update("UPDATE audit_event SET action = 'tampered' WHERE id = ?", id)
        ).hasMessageContaining("append-only");

        org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> jdbc.update("DELETE FROM audit_event WHERE id = ?", id)
        ).hasMessageContaining("append-only");
    }
}
