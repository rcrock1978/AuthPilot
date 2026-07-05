package com.authpilot.shared.infrastructure.security;

import org.springframework.security.access.expression.SecurityExpressionRoot;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Three-role RBAC per FR-015.
 *   clinic_admin > billing_manager > prior_auth_specialist
 * clinic_admin inherits billing-manager permissions; billing-manager inherits
 * prior-auth-specialist permissions.
 */
@Configuration
public class RoleHierarchyConfig {

    @Bean
    public RoleHierarchy roleHierarchy() {
        RoleHierarchyImpl hierarchy = new RoleHierarchyImpl();
        hierarchy.setHierarchy(
            "clinic_admin > billing_manager\n" +
            "billing_manager > prior_auth_specialist"
        );
        return hierarchy;
    }
}
