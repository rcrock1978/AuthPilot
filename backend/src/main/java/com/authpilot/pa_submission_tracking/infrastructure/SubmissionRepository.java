package com.authpilot.pa_submission_tracking.infrastructure;

import com.authpilot.pa_submission_tracking.domain.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface SubmissionRepository extends JpaRepository<Submission, UUID> {}
