package com.authpilot.shared.infrastructure.tenant;

import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Activates the {@code tenant_id} Hibernate filter on the current session.
 * Defense in depth alongside the Postgres RLS policies in V2__rls_policies.sql.
 */
@Component
public class TenantFilter {

    private final EntityManager entityManager;

    @Autowired
    public TenantFilter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public void enable(String tenantId) {
        Session session = entityManager.unwrap(Session.class);
        session.enableFilter("tenantFilter").setParameter("tenantId", tenantId);
    }

    public void disable() {
        Session session = entityManager.unwrap(Session.class);
        session.disableFilter("tenantFilter");
    }
}
