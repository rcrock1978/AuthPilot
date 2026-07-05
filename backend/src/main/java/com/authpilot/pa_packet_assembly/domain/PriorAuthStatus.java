package com.authpilot.pa_packet_assembly.domain;

public enum PriorAuthStatus {
    draft, assembling, assembled, gap_blocked, submitted, in_review,
    approved, denied, appealed, appeal_approved, appeal_denied, withdrawn, closed
}
