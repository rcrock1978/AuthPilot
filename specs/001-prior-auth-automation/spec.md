# Feature Specification: Prior Authorization Automation

**Feature Branch**: `001-prior-auth-automation`

**Created**: 2026-07-01

**Status**: Draft

**Input**: User description: "PRD 14 — AuthPilot: Prior-authorization automation agent for clinics and specialty practices that builds payer-specific PA requests, submits them, and chases status to approval."

## Clarifications

### Session 2026-07-03

- Q: What is the required PHI data retention period for completed/closed prior authorizations and their supporting clinical documents? → A: 10 years.
- Q: Which notification channels must AuthPilot support for SLA escalations, status changes, and appeal prompts? → A: In-app + email.
- Q: When the clearinghouse feed updates a payer rule and it is flagged for review, what approval workflow must AuthPilot enforce before the new rule takes effect? → A: Auto-apply low-risk changes (e.g., turnaround time updates, minor text corrections); require billing-manager approval for high-risk changes (e.g., new document requirements, medical-necessity criteria changes, submission-method changes).
- Q: How must the system prevent duplicate or conflicting submissions when two users act on the same PA at the same time? → A: Optimistic locking on PA state — first submit wins, conflicting action returns a clear conflict error and the user must reload.
- Q: What is the maximum acceptable end-to-end latency for PA status updates to appear on the worklist dashboard after the clearinghouse returns a decision? → A: ≤ 5 minutes end-to-end (clearinghouse → processing → dashboard), combining webhook ingestion where available with the configurable polling fallback.

### Session 2026-07-01

- Q: What user roles exist beyond the billing manager? → A: Three roles: billing-manager, prior-auth-specialist, clinic-admin.
- Q: How does the system track PA status with payers? → A: Poll clearinghouse API on a configurable schedule (e.g., every 4 hours).
- Q: Where do payer rules come from? → A: Clearinghouse data feed as the primary automated source, with manual entry for gaps and overrides.

### Session 2026-07-02

- Q: What is the expected data volume and tenant scale? → A: 50–500 PAs/month per tenant, 10–50 tenants in year 1.
- Q: What FHIR version and integration pattern for EHR data access? → A: FHIR R4 (US Core), pull-based patient document queries.
- Q: What clearinghouse/protocol for payer submission and status tracking? → A: Single clearinghouse REST API with polling (every 4h) plus optional webhooks for status updates.

### Role definitions

- **Billing manager**: Owns the end-to-end PA workflow; can configure payer rules, submit PAs, manage appeals, and view all analytics.
- **Prior-auth specialist**: Day-to-day PA operator; can assemble packets, request narrative drafts, submit PAs, and track status. Cannot modify payer rules or manage billing configuration.
- **Clinic admin**: Oversees practice configuration; manages provider accounts, user permissions, tenant settings, and audit logs. Cannot submit PAs or draft narratives.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Payer Rule Library (Priority: P1)

As a **practice billing manager**, I want a payer rule library so that I understand what each insurance plan requires before starting a prior auth.

**Why this priority**: Every prior auth depends on knowing payer-specific rules first — this is the foundation for all downstream automation.

**Independent Test**: Can be fully tested by a billing manager looking up requirements for a specific procedure code against a payer plan and seeing the complete checklist of required documents and criteria.

**Acceptance Scenarios**:

1. **Given** a billing manager is logged into AuthPilot, **When** they search for a payer plan by name or national plan ID, **Then** the system returns the plan's prior authorization requirements including document checklist, medical necessity criteria, and submission method.
2. **Given** a billing manager is viewing a payer rule, **When** they select a specific procedure code (CPT), **Then** the system shows whether prior auth is required, what documentation is needed, and any plan-specific nuances.
3. **Given** payer rules are updated by a payer, **When** the system receives the update, **Then** low-risk changes (e.g., turnaround time updates, minor text corrections) auto-apply with an audit-trail entry, while high-risk changes (e.g., new document requirements, medical-necessity criteria changes, submission-method changes) are flagged for billing-manager approval before taking effect.

---

### User Story 2 - Auto-Assembled PA Packets from EHR (Priority: P1)

As a **practice billing manager**, I want auto-assembled PA packets from the EHR so that I get measurable value with less manual effort.

**Why this priority**: Manual packet assembly is the most time-consuming part of the PA process — automating it delivers immediate staff-hour savings.

**Independent Test**: Can be fully tested by triggering a PA packet assembly for a known patient and procedure, then verifying the assembled packet contains all required fields and documents.

**Acceptance Scenarios**:

1. **Given** a billing manager initiates a prior auth request, **When** the system fetches the relevant patient data from the EHR, **Then** it assembles a complete PA packet including clinical notes, lab results, imaging reports, and relevant history.
2. **Given** an assembled packet is missing a required document, **When** the system detects the gap, **Then** it flags the missing item and notifies the billing manager rather than submitting an incomplete packet.
3. **Given** a prior auth request, **When** the system assembles the packet, **Then** it maps each clinical document to the specific payer requirement it satisfies.

---

### User Story 3 - Medical Necessity Narrative Drafting (Priority: P1)

As a **practice billing manager**, I want medical-necessity narrative drafting so that I get measurable value with less manual effort.

**Why this priority**: Writing the medical necessity narrative is the most skill-dependent part of the PA — AI drafting here has the highest impact on approval rates.

**Independent Test**: Can be fully tested by providing patient data and a procedure code, receiving a draft narrative, and verifying it cites relevant clinical guidelines and payer criteria.

**Acceptance Scenarios**:

1. **Given** a billing manager has assembled a PA packet, **When** they request a medical-necessity narrative draft, **Then** the system generates a draft that cites specific clinical guidelines and payer criteria.
2. **Given** a draft narrative is generated, **When** the billing manager reviews it, **Then** they can edit, approve, or request a revision before it is attached to the submission.
3. **Given** the system drafts a narrative, **When** payer-specific guidelines are available, **Then** the narrative is grounded against those guidelines with citations.

---

### User Story 4 - Submission & Status Tracking Agent (Priority: P2)

As a **practice billing manager**, I want a submission and status tracking agent so that I get measurable value with less manual effort.

**Why this priority**: Submission and follow-up is a recurring operational cost — automating the tracking loop reduces staff hours per PA.

**Independent Test**: Can be fully tested by submitting a PA packet via the system and observing the status updates as the agent tracks it through to decision.

**Acceptance Scenarios**:

1. **Given** a completed PA packet ready for submission, **When** the billing manager approves submission, **Then** the system submits it to the payer via the appropriate channel (portal, fax, clearinghouse) and records the submission.
2. **Given** a submitted PA, **When** the scheduled poll (configurable interval, default every 4 hours) queries the clearinghouse and finds no status update within the expected timeframe, **Then** it escalates with a notification to the billing manager.
3. **Given** a decision is returned by the clearinghouse poll, **When** the system processes it, **Then** it updates the PA status, notifies the billing manager, and (if denied) flags for appeal.

---

### User Story 5 - Denial Appeal Drafting (Priority: P2)

As a **practice billing manager**, I want denial appeal drafting so that I get measurable value with less manual effort.

**Why this priority**: Denial overturns directly improve revenue — automating appeal drafting accelerates the overturn cycle.

**Independent Test**: Can be fully tested by providing a denial reason and PA data, receiving a draft appeal letter, and verifying it addresses the specific denial reason with supporting evidence.

**Acceptance Scenarios**:

1. **Given** a denied PA with a specific denial reason, **When** the billing manager requests an appeal draft, **Then** the system generates a draft appeal addressing each denial reason with supporting evidence from the clinical record.
2. **Given** an appeal draft is generated, **When** the billing manager reviews it, **Then** they can edit, approve, or request revisions before submission.
3. **Given** a successful appeal, **When** the decision is received, **Then** the system updates the PA status and logs the overturn for reporting.

---

### User Story 6 - Worklist & SLA Dashboard (Priority: P3)

As a **practice billing manager**, I want a worklist and SLA dashboard so that I get measurable value with less manual effort.

**Why this priority**: Visibility into pending PAs and aging is essential for operational management but builds on the earlier automation.

**Independent Test**: Can be fully tested by viewing the dashboard and verifying it shows all pending PAs with their status, age, and SLA compliance.

**Acceptance Scenarios**:

1. **Given** a billing manager logs into AuthPilot, **When** they view the dashboard, **Then** they see a prioritized worklist of all pending PAs with payer, procedure, age, and days remaining before payer deadline.
2. **Given** a PA is approaching its payer deadline, **When** the SLA threshold is crossed, **Then** the system highlights the item and optionally sends a notification.
3. **Given** a billing manager completes a PA, **When** the status changes, **Then** the dashboard updates in real time and the completed item moves to the audit trail.

### Edge Cases

- What happens when the EHR is unreachable during packet assembly? The system should queue the request and retry with exponential backoff, notifying the user of the delay.
- What happens when payer rules have conflicting or outdated information? The system should flag conflicts for manual review and log the discrepancy.
- What happens when a payer portal is down during submission? The system should retry via an alternate channel if available, or queue for manual submission with clear instructions.
- How does the system handle partial data from the EHR (e.g., missing lab results)? It should assemble what is available, clearly mark gaps, and notify the user before submission.
- What happens when an AI-generated narrative hallucinates or cites non-existent guidelines? The eval guardrails should catch this before the draft is surfaced, and the system should regenerate with corrected grounding.
- What happens when two users attempt to submit the same PA simultaneously? Optimistic locking on the PA version field ensures the first submit wins; the second action receives a conflict response and the user must reload to see the updated state.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST allow billing managers and prior-auth specialists to search and view payer-specific prior authorization requirements including document checklists, medical necessity criteria, and submission methods.
- **FR-002**: System MUST integrate with the practice EHR via FHIR R4 (US Core) to pull patient clinical data (notes, labs, imaging, history) for packet assembly.
- **FR-003**: System MUST assemble a complete PA packet from EHR data, mapping each clinical document to the specific payer requirement it satisfies.
- **FR-004**: System MUST detect missing required documents in a PA packet and flag them to the user before submission.
- **FR-005**: System MUST draft medical-necessity narratives grounded against payer-specific clinical guidelines with citations.
- **FR-006**: System MUST allow users to review, edit, approve, or request revision of AI-generated narratives before they are attached to a submission.
- **FR-007**: System MUST submit PA packets to payers via a single clearinghouse REST API upon user approval, with fax as a fallback channel.
- **FR-008**: System MUST track PA status by polling the clearinghouse REST API (configurable interval, default 4h) and processing webhook callbacks when available, notifying users on status changes or when expected timeframes are exceeded.
- **FR-009**: System MUST draft denial appeal letters addressing each denial reason with supporting clinical evidence.
- **FR-010**: System MUST provide a prioritized worklist dashboard showing all pending PAs with payer, procedure, age, and SLA status.
- **FR-011**: System MUST maintain an append-only audit trail of all state-changing actions (submissions, status changes, appeals, edits).
- **FR-012**: System MUST enforce multi-tenant isolation so billing managers see only their practice's data.
- **FR-013**: System MUST log all AI interactions (prompts, outputs, citations, eval scores) for audit and quality monitoring.
- **FR-014**: System MUST allow users to provide feedback on AI-generated drafts (accept, reject, edit) to drive continuous improvement.
- **FR-015**: System MUST enforce role-based access control with three roles — billing-manager, prior-auth-specialist, clinic-admin — where clinic-admins manage provider accounts and user permissions, billing-managers configure payer rules and manage appeals, and prior-auth-specialists handle day-to-day PA operations without access to configuration.
- **FR-016**: System MUST deliver notifications for SLA escalations, PA status changes, missing-document flags, and appeal prompts through in-app inbox and email channels, with per-user notification preferences and an audit-trail record of each notification sent.
- **FR-017**: System MUST classify incoming payer-rule changes by risk: low-risk changes (e.g., turnaround time, minor text) auto-apply and are recorded in the audit trail; high-risk changes (e.g., new document requirements, medical-necessity criteria, submission-method changes) are queued for billing-manager approval and do not take effect until approved or rejected.
- **FR-018**: System MUST enforce optimistic concurrency control on prior-authorization state changes (assemble, submit, appeal, withdraw) so that conflicting actions return a conflict error and require a reload, preventing duplicate payer submissions.

### Key Entities *(include if feature involves data)*

- **PriorAuth**: A prior authorization request with status lifecycle (draft → assembled → submitted → decision → appealed/resolved).
- **PayerRule**: Insurance plan requirements for prior auth per procedure code, including document checklist, medical necessity criteria, submission method, and turnaround timeframes.
- **Packet**: The assembled bundle of clinical documents and forms mapped to payer requirements, ready for submission.
- **Appeal**: A denial response addressing specific denial reasons with supporting evidence from the clinical record.
- **ProviderAccount**: A practice with its provider identifiers (NPIs), payer contracts, and tenant configuration.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Billing managers can look up payer requirements for a procedure code in under 30 seconds.
- **SC-002**: Auto-assembled PA packets reduce manual assembly time by at least 70% compared to manual processes.
- **SC-003**: AI-drafted medical necessity narratives are accepted (approved with minor or no edits) at least 80% of the time.
- **SC-004**: Submission and status tracking agent reduces staff hours spent on PA follow-up by at least 50%.
- **SC-005**: Denial appeal drafts address the specific denial reason correctly at least 90% of the time.
- **SC-006**: Dashboard reflects real-time status of all pending PAs with less than 5-second delay from event to display.
- **SC-007**: System maintains 99.9% availability for the dashboard and core PA operations during business hours.
- **SC-008**: Tenant data isolation is verified by automated tests in CI with zero violations permitted.
- **SC-009**: PA status updates from the clearinghouse appear on the worklist dashboard within 5 minutes end-to-end (webhook or polling path combined) at the 95th percentile.

## Assumptions

- Practices have stable internet connectivity and access to their EHR system.
- EHR integration is via FHIR R4 (US Core) APIs using pull-based patient document queries — the most widely adopted standard in 2026.
- A single clearinghouse REST API is the primary submission and status tracking channel, with fax as fallback and optional webhook support for status updates.
- Payer rules are primarily sourced from a clearinghouse data feed (automated ingestion), with manual entry available for rules not covered by the feed or for custom overrides.
- Mobile support beyond a responsive web interface is out of scope for the initial release.
- On-prem self-hosting is out of scope for MVP (cloud-first).
- The system begins with English-only support; i18n-ready architecture but not localized at launch.
- Data volume: 50–500 PAs/month per tenant with 10–50 tenants expected in year 1.
- PHI retention: completed/closed prior authorizations and their supporting clinical documents are retained for 10 years from the date the PA is closed (decision rendered, appeal resolved, or withdrawn), after which they are securely purged in accordance with HIPAA. Audit-trail records follow the same retention window.
- Notification delivery: SLA escalations, status changes, missing-document flags, and appeal prompts are delivered via in-app inbox and email. SMS is not in scope for the initial release; each user can opt out of non-critical email categories from their profile.
- "Business hours" for SC-007 is defined as 06:00–22:00 US/Eastern, Monday–Friday, excluding US federal holidays; availability outside this window is excluded from the SC-007 target.
