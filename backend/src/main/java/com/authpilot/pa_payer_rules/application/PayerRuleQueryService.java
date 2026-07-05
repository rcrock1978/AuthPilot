package com.authpilot.pa_payer_rules.application;

import com.authpilot.pa_payer_rules.domain.PayerRule;
import com.authpilot.pa_payer_rules.infrastructure.PayerRuleRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Read-side service for the payer rule library. Implements FR-001.
 *
 * Search is by (payerId, planId, cptCode, status). Callers may omit fields by
 * passing null; the repository composes the query accordingly.
 */
@Service
public class PayerRuleQueryService {

    private final PayerRuleRepository repository;

    public PayerRuleQueryService(PayerRuleRepository repository) {
        this.repository = repository;
    }

    public List<PayerRule> search(UUID tenantId,
                                  String payerId,
                                  String planId,
                                  String cptCode,
                                  String status) {
        if (payerId == null || planId == null || cptCode == null) {
            throw new IllegalArgumentException("payerId, planId, cptCode are required");
        }
        return repository.findByTenantIdAndPayerIdAndPlanIdAndCptCodeAndStatus(
            tenantId, payerId, planId, cptCode, status == null ? "active" : status);
    }

    public Optional<PayerRule> latestActive(UUID tenantId, String payerId, String planId, String cptCode) {
        return repository.findTopByTenantIdAndPayerIdAndPlanIdAndCptCodeAndStatusOrderByVersionDesc(
            tenantId, payerId, planId, cptCode, "active");
    }
}
