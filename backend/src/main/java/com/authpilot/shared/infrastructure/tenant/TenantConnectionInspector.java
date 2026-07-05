package com.authpilot.shared.infrastructure.tenant;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

/**
 * Hibernate {@code StatementInspector} that injects the Postgres session
 * variable {@code app.current_tenant} on the first statement of every
 * connection. The RLS policies in V2 and V9 read this variable via
 * {@code current_tenant_id()}.
 *
 * The tenant id is taken from the Spring Security context by
 * {@link TenantContext}; a fallback is intentionally absent — outside a
 * request thread (e.g. a scheduled job), the connection inherits whatever
 * the prior session variable was, and the RLS policy denies all rows.
 */
@Component
@Configuration
public class TenantConnectionInspector implements StatementInspector {

    private final TenantContext tenantContext;

    @Autowired
    public TenantConnectionInspector(TenantContext tenantContext) {
        this.tenantContext = tenantContext;
    }

    @Override
    public String inspect(String sql) {
        String tenantId = tenantContext.currentTenantIdOrNull();
        if (tenantId == null || tenantId.isBlank()) {
            return sql;
        }
        // SET LOCAL is scoped to the current transaction; with the JDBC
        // connection-per-request model this is sufficient.
        return "SET LOCAL app.current_tenant = '" + escape(tenantId) + "';\n" + sql;
    }

    private String escape(String s) {
        return s.replace("'", "''");
    }
}
