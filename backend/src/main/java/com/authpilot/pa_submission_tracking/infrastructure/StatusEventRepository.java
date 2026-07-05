package com.authpilot.pa_submission_tracking.infrastructure;

import com.authpilot.pa_submission_tracking.domain.StatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StatusEventRepository extends JpaRepository<StatusEvent, UUID> {
    List<StatusEvent> findByPriorAuthIdOrderByReceivedAtDesc(UUID priorAuthId);
}
