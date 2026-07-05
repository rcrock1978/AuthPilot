package com.authpilot.pa_packet_assembly.infrastructure;

import com.authpilot.pa_packet_assembly.domain.PriorAuth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PriorAuthRepository extends JpaRepository<PriorAuth, UUID> {}
