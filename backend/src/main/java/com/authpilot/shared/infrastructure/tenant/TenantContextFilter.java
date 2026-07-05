package com.authpilot.shared.infrastructure.tenant;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Sets the Postgres session variable {@code app.current_tenant} on every
 * connection acquired for this request. The RLS policy in V2__rls_policies.sql
 * reads this variable via {@code current_tenant_id()}.
 */
@Component
public class TenantContextFilter extends OncePerRequestFilter {

    private final TenantFilter tenantFilter;

    public TenantContextFilter(TenantFilter tenantFilter) {
        this.tenantFilter = tenantFilter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            String tenantId = jwt.getClaimAsString("tenant_id");
            if (tenantId != null) {
                tenantFilter.enable(tenantId);
            }
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            tenantFilter.disable();
        }
    }
}
