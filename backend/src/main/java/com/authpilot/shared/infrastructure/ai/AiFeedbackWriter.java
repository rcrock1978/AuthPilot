package com.authpilot.shared.infrastructure.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Writes user-feedback signals (approve/reject/revise) to
 * {@code ai_interaction_log.guardrail_flags} so the Ragas harness can compute
 * SC-003 (≥ 80% accept-with-minor-edits rate). See FR-014 + T141.
 */
@Component
public class AiFeedbackWriter {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public AiFeedbackWriter(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public void record(UUID interactionId, String decision, String editedText, String comments) {
        Map<String, Object> feedback = Map.of(
            "decision", decision,
            "edited_text", editedText == null ? "" : editedText,
            "comments", comments == null ? "" : comments,
            "decided_at", OffsetDateTime.now().toString()
        );
        try {
            jdbc.update(
                "UPDATE ai_interaction_log SET guardrail_flags = COALESCE(guardrail_flags, '{}'::jsonb) || ?::jsonb WHERE id = ?",
                objectMapper.writeValueAsString(feedback),
                interactionId
            );
        } catch (Exception e) {
            // Never let observability break the user-facing decision.
        }
    }
}
