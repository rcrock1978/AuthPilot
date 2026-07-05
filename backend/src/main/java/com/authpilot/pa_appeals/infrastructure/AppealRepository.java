package com.authpilot.pa_appeals.infrastructure;

import com.authpilot.pa_appeals.domain.Appeal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AppealRepository extends JpaRepository<Appeal, UUID> {
    List<Appeal> findByPriorAuthId(UUID priorAuthId);
}
