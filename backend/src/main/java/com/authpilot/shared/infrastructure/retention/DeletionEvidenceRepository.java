package com.authpilot.shared.infrastructure.retention;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface DeletionEvidenceRepository extends JpaRepository<DeletionEvidence, UUID> {}
