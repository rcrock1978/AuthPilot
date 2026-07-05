package com.authpilot.shared.infrastructure.tenant;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Resolves the current request's tenant id from the security context. Used by
 * the {@code TenantConnectionInspector} to issue {@code SET LOCAL
 * app.current_tenant = '<uuid>'} on every JDBC connection, so the RLS
 * policies in V2__rls_policies.sql and V9__rls_and_tamper_evidence.sql can
 * filter rows. The Hibernate {@code @Filter} wired in {@code TenantFilter}
 * is the in-process layer; this is the JDBC layer.
 */
@Component
public class TenantContext {

    public String currentTenantIdOrNull() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            return jwt.getClaimAsString("tenant_id");
        }
        return null;
    }
}
