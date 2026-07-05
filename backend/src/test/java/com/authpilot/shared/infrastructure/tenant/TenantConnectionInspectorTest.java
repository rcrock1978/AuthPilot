package com.authpilot.shared.infrastructure.tenant;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TenantConnectionInspectorTest {

    private final TenantContext tenantContext = new TenantContext();
    private final TenantConnectionInspector inspector = new TenantConnectionInspector(tenantContext);

    @AfterEach
    void clear() { SecurityContextHolder.clearContext(); }

    @Test
    void prefixes_set_local_when_tenant_id_present() {
        authenticateAs("11111111-1111-1111-1111-111111111111");
        String out = inspector.inspect("SELECT 1");
        assertThat(out).startsWith("SET LOCAL app.current_tenant = '11111111-1111-1111-1111-111111111111';");
        assertThat(out).endsWith("SELECT 1");
    }

    @Test
    void escapes_single_quote_in_tenant_id() {
        // The JWT claim should never contain quotes, but defense in depth.
        authenticateAs("a'b");
        String out = inspector.inspect("SELECT 1");
        assertThat(out).contains("SET LOCAL app.current_tenant = 'a''b';");
    }

    @Test
    void pass_through_when_no_security_context() {
        String out = inspector.inspect("SELECT 1");
        assertThat(out).isEqualTo("SELECT 1");
    }

    private void authenticateAs(String tenantId) {
        Jwt jwt = Jwt.withTokenValue("token")
            .header("alg", "none")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60))
            .claim("tenant_id", tenantId)
            .claim("sub", "user-1")
            .build();
        var auth = new UsernamePasswordAuthenticationToken(jwt, "n/a", List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
