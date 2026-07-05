package com.authpilot.pa_payer_rules.infrastructure;

import com.authpilot.pa_payer_rules.domain.PayerRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PayerRuleRepository extends JpaRepository<PayerRule, UUID> {
    List<PayerRule> findByTenantIdAndPayerIdAndPlanIdAndCptCodeAndStatus(
        UUID tenantId, String payerId, String planId, String cptCode, String status);
    Optional<PayerRule> findTopByTenantIdAndPayerIdAndPlanIdAndCptCodeAndStatusOrderByVersionDesc(
        UUID tenantId, String payerId, String planId, String cptCode, String status);
}
