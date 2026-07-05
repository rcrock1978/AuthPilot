package com.authpilot.pa_reporting.infrastructure;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import com.authpilot.pa_packet_assembly.infrastructure.PriorAuthRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Read-model projection for the worklist. In the fuller impl this materializes
 * a per-tenant JSONB view updated by the {@code pa.lifecycle.v1} consumer; the
 * skeleton reads straight from the prior_auth table since per-tenant scale is
 * small (10–50 tenants, 50–500 PAs/month per the spec assumptions).
 */
@Component
public class WorklistProjection {

    private final PriorAuthRepository repository;

    public WorklistProjection(PriorAuthRepository repository) {
        this.repository = repository;
    }

    public List<PriorAuth> rows() {
        return repository.findAll();
    }
}
