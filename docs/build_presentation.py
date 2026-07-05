"""Generate the AuthPilot client/stakeholder presentation as a .pptx file.

Run from the repo root:  python3 docs/build_presentation.py
Output: docs/AuthPilot-Presentation.pptx
"""
from __future__ import annotations

from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.util import Inches, Pt, Emu


# ---- Theme ------------------------------------------------------------------

# Modern, clinical, calm palette. Dark navy + teal accent + warm coral highlight.
NAVY = RGBColor(0x0B, 0x1F, 0x3A)
SLATE = RGBColor(0x33, 0x4E, 0x68)
TEAL = RGBColor(0x00, 0x9B, 0x8A)
CORAL = RGBColor(0xFF, 0x6F, 0x61)
MIST = RGBColor(0xF4, 0xF6, 0xFA)
CLOUD = RGBColor(0xE8, 0xEE, 0xF5)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
GOLD = RGBColor(0xF6, 0xB7, 0x3A)
INK = RGBColor(0x1A, 0x1A, 0x1A)

# 16:9 widescreen.
prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)
SW = prs.slide_width
SH = prs.slide_height

BLANK = prs.slide_layouts[6]


# ---- Helpers ----------------------------------------------------------------

def add_rect(slide, x, y, w, h, fill, line=None):
    shape = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, x, y, w, h)
    shape.fill.solid()
    shape.fill.fore_color.rgb = fill
    if line is None:
        shape.line.fill.background()
    else:
        shape.line.color.rgb = line
    shape.shadow.inherit = False
    return shape


def add_text(slide, x, y, w, h, text, *, size=18, bold=False, color=INK,
             align=PP_ALIGN.LEFT, anchor=MSO_ANCHOR.TOP, font="Calibri"):
    tb = slide.shapes.add_textbox(x, y, w, h)
    tf = tb.text_frame
    tf.word_wrap = True
    tf.margin_left = Pt(0)
    tf.margin_right = Pt(0)
    tf.margin_top = Pt(0)
    tf.margin_bottom = Pt(0)
    tf.vertical_anchor = anchor
    lines = text if isinstance(text, list) else [text]
    for i, line in enumerate(lines):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = align
        run = p.add_run()
        run.text = line
        run.font.name = font
        run.font.size = Pt(size)
        run.font.bold = bold
        run.font.color.rgb = color
    return tb


def add_bullets(slide, x, y, w, h, items, *, size=18, color=INK, font="Calibri",
                line_spacing=1.25, bullet_color=TEAL):
    tb = slide.shapes.add_textbox(x, y, w, h)
    tf = tb.text_frame
    tf.word_wrap = True
    tf.margin_left = Pt(0)
    tf.margin_right = Pt(0)
    tf.margin_top = Pt(0)
    tf.margin_bottom = Pt(0)
    for i, item in enumerate(items):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = PP_ALIGN.LEFT
        p.line_spacing = line_spacing
        p.space_after = Pt(8)
        # Marker
        marker = p.add_run()
        marker.text = "▎  "
        marker.font.name = font
        marker.font.size = Pt(size)
        marker.font.bold = True
        marker.font.color.rgb = bullet_color
        # Body
        body = p.add_run()
        body.text = item
        body.font.name = font
        body.font.size = Pt(size)
        body.font.color.rgb = color
    return tb


def add_footer(slide, page_number, total):
    add_rect(slide, 0, SH - Inches(0.35), SW, Inches(0.35), NAVY)
    add_text(slide, Inches(0.5), SH - Inches(0.32), Inches(8), Inches(0.3),
             "AuthPilot · Prior-authorization automation", size=10, color=WHITE,
             anchor=MSO_ANCHOR.MIDDLE)
    add_text(slide, SW - Inches(1.5), SH - Inches(0.32), Inches(1), Inches(0.3),
             f"{page_number} / {total}", size=10, color=WHITE,
             align=PP_ALIGN.RIGHT, anchor=MSO_ANCHOR.MIDDLE)


def add_title_band(slide, title, eyebrow=None):
    add_rect(slide, 0, 0, SW, Inches(1.0), NAVY)
    add_rect(slide, 0, Inches(1.0), SW, Inches(0.06), TEAL)
    if eyebrow:
        add_text(slide, Inches(0.6), Inches(0.18), Inches(8), Inches(0.3),
                 eyebrow.upper(), size=11, bold=True, color=TEAL, font="Calibri")
    add_text(slide, Inches(0.6), Inches(0.42), Inches(12), Inches(0.6),
             title, size=28, bold=True, color=WHITE, font="Calibri")


# ---- Slide builders ---------------------------------------------------------

def slide_cover():
    s = prs.slides.add_slide(BLANK)
    # Full-bleed background.
    add_rect(s, 0, 0, SW, SH, NAVY)
    # Accent shapes.
    add_rect(s, 0, Inches(0.8), SW, Inches(0.06), TEAL)
    add_rect(s, 0, SH - Inches(0.06), SW, Inches(0.06), CORAL)

    # Title.
    add_text(s, Inches(0.8), Inches(2.0), Inches(11), Inches(1.4),
             "AuthPilot", size=72, bold=True, color=WHITE)
    add_text(s, Inches(0.8), Inches(3.3), Inches(11), Inches(0.8),
             "Prior-authorization automation for clinics and specialty practices",
             size=22, color=TEAL)

    # Tagline card.
    add_rect(s, Inches(0.8), Inches(4.4), Inches(11.7), Inches(1.3), SLATE)
    add_text(s, Inches(1.0), Inches(4.5), Inches(11.5), Inches(1.1),
             ["From chart to payer decision — without the chase."],
             size=22, color=WHITE, anchor=MSO_ANCHOR.MIDDLE)

    # Footer.
    add_text(s, Inches(0.8), Inches(6.4), Inches(11.7), Inches(0.5),
             "Stakeholder presentation  ·  v1.0  ·  Q3 2026",
             size=12, color=TEAL, align=PP_ALIGN.LEFT)


def slide_problem(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "The problem: prior authorization is bleeding the clinic dry", eyebrow="Why AuthPilot")

    add_bullets(s, Inches(0.6), Inches(1.4), Inches(7.3), Inches(5.4), [
        "**43 PAs per week** per physician on average (AMA 2024).",
        "**93%** report care delays tied to the process.",
        "**85%** describe the burden as high or extremely high.",
        "Every bounced packet is a delayed procedure and a written-off visit.",
        "Denials cost revenue; slow appeals cost revenue twice.",
        "The work is repetitive, error-prone, and pulls clinicians away from care.",
    ], size=18)

    # Right-hand callout card.
    add_rect(s, Inches(8.3), Inches(1.4), Inches(4.5), Inches(5.4), MIST)
    add_rect(s, Inches(8.3), Inches(1.4), Inches(0.12), Inches(5.4), CORAL)
    add_text(s, Inches(8.55), Inches(1.6), Inches(4.1), Inches(0.5),
             "The cost we are paying", size=14, bold=True, color=CORAL)
    add_bullets(s, Inches(8.55), Inches(2.1), Inches(4.1), Inches(4.6), [
        "200 PAs / month at 30 min each ≈ **100 staff-hours**",
        "50% of that time is **follow-up, not assembly**",
        "Average appeal overturn window: **45 days**",
        "Net: every clinic leaves **5–10% of authorized revenue** on the table",
    ], size=14, color=INK, bullet_color=CORAL, line_spacing=1.15)

    add_footer(s, 2, total)


def slide_what_it_does(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "What AuthPilot does", eyebrow="The product")

    # Four feature cards across the top.
    card_w = Inches(2.95)
    card_h = Inches(2.5)
    y = Inches(1.5)
    gap = Inches(0.15)
    x0 = Inches(0.6)

    cards = [
        ("01", "Find the rule", "Search by payer, plan, and CPT. Get the exact document checklist, medical-necessity criteria, and submission method in seconds.", TEAL),
        ("02", "Assemble the packet", "Pull clinical data from the EHR via FHIR R4. Map each document to the payer requirement it satisfies. Flag any gaps before submission.", TEAL),
        ("03", "Draft the narrative", "LLM-grounded medical-necessity letter, cited to the payer's own clinical guidelines. Ragas eval gate. Human approves.", TEAL),
        ("04", "Submit & track", "Push to the clearinghouse via REST. Poll every 4h. Accept webhooks. SLA dashboard. Appeal drafts on denial.", TEAL),
    ]
    for i, (num, title, body, accent) in enumerate(cards):
        x = x0 + i * (card_w + gap)
        add_rect(s, x, y, card_w, card_h, MIST)
        add_rect(s, x, y, card_w, Inches(0.12), accent)
        add_text(s, x + Inches(0.2), y + Inches(0.2), card_w - Inches(0.4), Inches(0.4),
                 num, size=12, bold=True, color=accent)
        add_text(s, x + Inches(0.2), y + Inches(0.55), card_w - Inches(0.4), Inches(0.5),
                 title, size=18, bold=True, color=NAVY)
        add_text(s, x + Inches(0.2), y + Inches(1.05), card_w - Inches(0.4), card_h - Inches(1.2),
                 body, size=12, color=INK)

    # Bottom band: 4 user outcomes.
    add_rect(s, Inches(0.6), Inches(4.4), Inches(12.1), Inches(2.4), CLOUD)
    add_text(s, Inches(0.85), Inches(4.55), Inches(11.6), Inches(0.4),
             "What that means for a clinic doing 200 PAs / month", size=16, bold=True, color=NAVY)
    outcomes = [
        ("70%", "less packet-assembly time", TEAL),
        ("50%", "fewer follow-up hours", TEAL),
        ("80%", "AI narratives accepted", TEAL),
        ("90%", "appeals that address the reason", TEAL),
    ]
    ox = Inches(0.85)
    ow = Inches(2.85)
    oy = Inches(5.05)
    for i, (big, small, color) in enumerate(outcomes):
        add_text(s, ox + i * (ow + Inches(0.05)), oy, ow, Inches(0.9),
                 big, size=44, bold=True, color=color, align=PP_ALIGN.CENTER)
        add_text(s, ox + i * (ow + Inches(0.05)), oy + Inches(0.95), ow, Inches(0.8),
                 small, size=12, color=INK, align=PP_ALIGN.CENTER)

    add_footer(s, 3, total)


def slide_workflow(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "How it works — end to end", eyebrow="User journey")

    # 6 nodes in two rows. We render them as boxes with arrows between.
    # Layout: top row (1,2,3) bottom row (4,5,6). Vertical arrows connect.
    node_w = Inches(3.9)
    node_h = Inches(1.7)
    x_left = Inches(0.6)
    x_mid = Inches(4.7)
    x_right = Inches(8.8)
    y_top = Inches(1.5)
    y_bot = Inches(4.5)

    nodes = [
        (x_left, y_top, "1. Look up the rule", "Search payer/plan/CPT → checklist, criteria, submission method. < 30s."),
        (x_mid, y_top, "2. Assemble the packet", "FHIR R4 pulls clinical data; map each doc to a payer requirement; flag gaps."),
        (x_right, y_top, "3. Draft the narrative", "LLM + payer guidelines, cited. Ragas gate. Human approves."),
        (x_left, y_bot, "4. Submit", "Clearinghouse REST. Fax fallback. Status reference recorded."),
        (x_mid, y_bot, "5. Track SLA", "Poll every 4h + webhooks. Worklist sorted by deadline. In-app + email alerts."),
        (x_right, y_bot, "6. Appeal if denied", "AI agent drafts a per-reason letter. Billing manager reviews, edits, submits."),
    ]
    for (x, y, title, body) in nodes:
        add_rect(s, x, y, node_w, node_h, MIST)
        add_rect(s, x, y, Inches(0.12), node_h, CORAL)
        add_text(s, x + Inches(0.3), y + Inches(0.2), node_w - Inches(0.5), Inches(0.4),
                 title, size=16, bold=True, color=NAVY)
        add_text(s, x + Inches(0.3), y + Inches(0.65), node_w - Inches(0.5), node_h - Inches(0.7),
                 body, size=12, color=INK)

    # Arrows: top row left-to-right; right column down; bottom row right-to-left.
    # Top arrows: 1→2, 2→3
    def arrow_right(x, y):
        s.shapes.add_shape(MSO_SHAPE.RIGHT_ARROW, x, y, Inches(0.4), Inches(0.4))
    arrow_right(x_left + node_w + Inches(-0.05), y_top + node_h / 2 - Inches(0.2))
    arrow_right(x_mid + node_w + Inches(-0.05), y_top + node_h / 2 - Inches(0.2))

    # Down arrow from 3 to 6
    s.shapes.add_shape(MSO_SHAPE.DOWN_ARROW,
                       x_right + node_w / 2 - Inches(0.2),
                       y_top + node_h + Inches(0.2),
                       Inches(0.4), Inches(1.1))

    # Bottom arrows: 6→5, 5→4 (right to left)
    arrow_left_x = x_mid - Inches(0.35)
    s.shapes.add_shape(MSO_SHAPE.LEFT_ARROW, arrow_left_x, y_bot + node_h / 2 - Inches(0.2),
                       Inches(0.4), Inches(0.4))
    s.shapes.add_shape(MSO_SHAPE.LEFT_ARROW, x_left + node_w - Inches(0.05),
                       y_bot + node_h / 2 - Inches(0.2),
                       Inches(0.4), Inches(0.4))

    add_footer(s, 4, total)


def slide_personas(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "Three personas, one platform", eyebrow="Users & access")

    roles = [
        ("Billing Manager", "Owns the workflow", TEAL,
         "Configures payer rules · approves high-risk changes · manages appeals · reviews analytics"),
        ("Prior-Auth Specialist", "Day-to-day operator", CORAL,
         "Assembles packets · reviews drafts · submits PAs · tracks status"),
        ("Clinic Admin", "Practice configuration", GOLD,
         "Manages provider accounts · user permissions · tenant settings · audit logs"),
    ]
    card_w = Inches(4.0)
    card_h = Inches(4.5)
    y = Inches(1.6)
    gap = Inches(0.2)
    x0 = Inches(0.6)

    for i, (name, sub, color, body) in enumerate(roles):
        x = x0 + i * (card_w + gap)
        add_rect(s, x, y, card_w, card_h, MIST)
        add_rect(s, x, y, card_w, Inches(0.7), color)
        add_text(s, x + Inches(0.3), y + Inches(0.15), card_w - Inches(0.5), Inches(0.4),
                 name, size=20, bold=True, color=WHITE)
        add_text(s, x + Inches(0.3), y + Inches(0.85), card_w - Inches(0.5), Inches(0.4),
                 sub, size=14, bold=True, color=color)
        add_text(s, x + Inches(0.3), y + Inches(1.45), card_w - Inches(0.5), card_h - Inches(1.6),
                 body, size=14, color=INK)

    add_text(s, Inches(0.6), Inches(6.4), Inches(12.1), Inches(0.4),
             "Role-based access control is enforced at the backend; the frontend never makes authorization decisions.",
             size=12, color=SLATE, align=PP_ALIGN.LEFT)

    add_footer(s, 5, total)


def slide_architecture(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "Architecture — bounded contexts, clean lines", eyebrow="How it's built")

    # Five bounded-context cards across the top half.
    bc = [
        ("Payer Rules", "library, ingest, risk classification", TEAL),
        ("Packet Assembly", "FHIR, gap detection, narrative", TEAL),
        ("Submission & Tracking", "REST + fax, polling, webhooks, SLA", TEAL),
        ("Appeals", "denial-reason retrieval, draft", TEAL),
        ("Reporting", "worklist projection, read models", TEAL),
    ]
    box_w = Inches(2.4)
    box_h = Inches(1.6)
    bx0 = Inches(0.4)
    by = Inches(1.5)
    for i, (name, sub, color) in enumerate(bc):
        x = bx0 + i * (box_w + Inches(0.1))
        add_rect(s, x, by, box_w, box_h, MIST)
        add_rect(s, x, by, box_w, Inches(0.1), color)
        add_text(s, x + Inches(0.15), by + Inches(0.2), box_w - Inches(0.3), Inches(0.4),
                 name, size=14, bold=True, color=NAVY)
        add_text(s, x + Inches(0.15), by + Inches(0.65), box_w - Inches(0.3), Inches(0.9),
                 sub, size=11, color=INK)

    # Shared / infrastructure strip.
    add_rect(s, Inches(0.4), Inches(3.4), Inches(12.5), Inches(1.4), CLOUD)
    add_text(s, Inches(0.6), Inches(3.5), Inches(12.0), Inches(0.4),
             "Shared", size=14, bold=True, color=NAVY)
    add_text(s, Inches(0.6), Inches(3.85), Inches(12.0), Inches(0.9),
             "OIDC + RBAC   ·   Postgres + RLS + Hibernate filters   ·   append-only audit + hash chain   ·   OpenTelemetry + NDJSON logs   ·   Azure Service Bus events",
             size=12, color=INK)

    # Tech stack table at the bottom.
    stack = [
        ("Backend", "Java 21 · Spring Boot 3.x", TEAL),
        ("AI Service", "Python 3.12 · FastAPI · LangChain · pgvector · Ragas", TEAL),
        ("Frontend", "Next.js 15 · React 19 · Tailwind · shadcn/ui", TEAL),
        ("Data", "PostgreSQL + pgvector · Redis", TEAL),
        ("Messaging", "Azure Service Bus (per-PA sessions, DLQ)", TEAL),
        ("Infra", "Docker · Kubernetes (AKS) · Helm · Terraform", TEAL),
    ]
    sx = Inches(0.4)
    sy = Inches(5.0)
    sw = Inches(6.2)
    sh = Inches(0.4)
    for i, (k, v, color) in enumerate(stack):
        col = i % 2
        row = i // 2
        x = sx + col * (sw + Inches(0.2))
        y = sy + row * sh
        add_text(s, x, y, Inches(1.4), sh, k, size=12, bold=True, color=color)
        add_text(s, x + Inches(1.4), y, sw - Inches(1.4), sh, v, size=12, color=INK)

    add_text(s, Inches(0.4), Inches(6.85), Inches(12.5), Inches(0.4),
             "Dependencies point inward. Cross-context collaboration goes through events. ArchUnit enforces the rules in CI.",
             size=12, color=SLATE)

    add_footer(s, 6, total)


def slide_ai_safety(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "AI you can put in front of a clinic", eyebrow="Safety & guardrails")

    layers = [
        ("01", "PHI redaction", "Presidio + custom regex for SSN/MRN/NPI/phone. Raw clinical text never leaves the trusted zone.", TEAL),
        ("02", "Structured retrieval", "LLM cites only the chunks actually retrieved from the curated guideline store. Fabricated citations are detectable.", TEAL),
        ("03", "Ragas eval gate", "Every draft scored for groundedness, faithfulness, and answer relevance. Below threshold → regenerate with tighter context.", TEAL),
        ("04", "Output safety guardrail", "Regex + classifier blocks fabricated PMIDs, dangerous advice, and residual PHI. Blocked drafts are never returned.", TEAL),
        ("05", "Human-in-the-loop", "Drafts surface as awaiting_review. A user must approve, reject, or request revision before anything is submitted.", TEAL),
        ("06", "Per-interaction logging", "Tokens, cost, latency, retrieved chunks, eval scores, trace id — written to ai_interaction_log for every call.", TEAL),
    ]
    card_w = Inches(4.0)
    card_h = Inches(2.4)
    gap = Inches(0.2)
    x0 = Inches(0.6)
    y0 = Inches(1.4)
    for i, (num, title, body, color) in enumerate(layers):
        col = i % 3
        row = i // 3
        x = x0 + col * (card_w + gap)
        y = y0 + row * (card_h + Inches(0.2))
        add_rect(s, x, y, card_w, card_h, MIST)
        add_rect(s, x, y, Inches(0.12), card_h, color)
        add_text(s, x + Inches(0.3), y + Inches(0.2), card_w - Inches(0.5), Inches(0.4),
                 num, size=12, bold=True, color=color)
        add_text(s, x + Inches(0.3), y + Inches(0.55), card_w - Inches(0.5), Inches(0.5),
                 title, size=16, bold=True, color=NAVY)
        add_text(s, x + Inches(0.3), y + Inches(1.0), card_w - Inches(0.5), card_h - Inches(1.1),
                 body, size=12, color=INK)

    add_text(s, Inches(0.6), Inches(6.7), Inches(12.1), Inches(0.4),
             "Every AI call is auditable. Every blocked draft is logged. Every user decision feeds the next eval cycle.",
             size=12, color=SLATE, align=PP_ALIGN.LEFT)

    add_footer(s, 7, total)


def slide_security(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "Security & compliance by design", eyebrow="Trust")

    # Two columns.
    add_text(s, Inches(0.6), Inches(1.4), Inches(6.0), Inches(0.5),
             "Multi-tenant isolation", size=18, bold=True, color=NAVY)
    add_bullets(s, Inches(0.6), Inches(1.95), Inches(6.0), Inches(4.0), [
        "Postgres row-level security on every table.",
        "Session variable `app.current_tenant` set on every connection.",
        "Hibernate `@Filter` as a defense-in-depth layer.",
        "Tenant-isolation tests in CI: **zero violations** permitted.",
    ], size=14, line_spacing=1.2)

    add_text(s, Inches(7.0), Inches(1.4), Inches(6.0), Inches(0.5),
             "Audit & retention", size=18, bold=True, color=NAVY)
    add_bullets(s, Inches(7.0), Inches(1.95), Inches(6.0), Inches(4.0), [
        "Append-only audit trail with **hash chain** for tamper-evidence.",
        "DB-level triggers block UPDATE / DELETE on audit rows.",
        "**10-year** retention for completed PAs, audit, and AI logs.",
        "Purged rows leave a deletion-evidence hash.",
    ], size=14, line_spacing=1.2)

    # Bottom band: governance.
    add_rect(s, Inches(0.6), Inches(5.5), Inches(12.1), Inches(1.3), CLOUD)
    add_text(s, Inches(0.85), Inches(5.6), Inches(11.6), Inches(0.5),
             "Governance", size=16, bold=True, color=NAVY)
    add_bullets(s, Inches(0.85), Inches(6.0), Inches(11.6), Inches(0.8), [
        "Five-principle constitution gates every release (spec-first, clean architecture, quality gates, security & compliance, AI quality & observability).",
        "Every PR must reference the relevant FR-### / SC-### IDs from the spec.",
    ], size=12, line_spacing=1.1)

    add_footer(s, 8, total)


def slide_metrics(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "What success looks like", eyebrow="Measurable outcomes")

    metrics = [
        ("SC-001", "Rule lookup < 30s", TEAL),
        ("SC-002", "Packet assembly time −70%", TEAL),
        ("SC-003", "AI narratives accepted ≥ 80%", TEAL),
        ("SC-004", "PA follow-up hours −50%", TEAL),
        ("SC-005", "Appeals addressing the reason ≥ 90%", TEAL),
        ("SC-006", "Dashboard refresh < 5s", TEAL),
        ("SC-007", "99.9% availability in business hours", TEAL),
        ("SC-008", "Tenant-isolation: 0 violations in CI", TEAL),
        ("SC-009", "Status updates end-to-end < 5 min p95", TEAL),
    ]
    card_w = Inches(4.0)
    card_h = Inches(1.5)
    x0 = Inches(0.6)
    y0 = Inches(1.5)
    gap = Inches(0.2)
    for i, (code, text, color) in enumerate(metrics):
        col = i % 3
        row = i // 3
        x = x0 + col * (card_w + gap)
        y = y0 + row * (card_h + Inches(0.2))
        add_rect(s, x, y, card_w, card_h, MIST)
        add_rect(s, x, y, Inches(1.2), card_h, color)
        add_text(s, x, y, Inches(1.2), card_h, code, size=18, bold=True, color=WHITE,
                 align=PP_ALIGN.CENTER, anchor=MSO_ANCHOR.MIDDLE)
        add_text(s, x + Inches(1.4), y + Inches(0.2), card_w - Inches(1.6), card_h - Inches(0.4),
                 text, size=14, color=INK, anchor=MSO_ANCHOR.MIDDLE)

    add_text(s, Inches(0.6), Inches(6.8), Inches(12.1), Inches(0.4),
             "Quality gates are non-negotiable. Every release is gated by automated tests, AI evals, SAST, SCA, secret scan, and container signing.",
             size=12, color=SLATE, align=PP_ALIGN.LEFT)

    add_footer(s, 9, total)


def slide_rollout(total):
    s = prs.slides.add_slide(BLANK)
    add_title_band(s, "Rollout and next steps", eyebrow="Plan")

    # Timeline.
    add_rect(s, Inches(0.6), Inches(1.7), Inches(12.1), Inches(0.08), TEAL)
    milestones = [
        ("Q3 2026", "MVP — Payer rules + packet assembly + submission + worklist"),
        ("Q4 2026", "Narrative drafting + appeals + multi-tenant pilot with 3 clinics"),
        ("Q1 2027", "GA — full feature set; 50–500 PAs / month per tenant; 10–50 tenants"),
        ("Q2 2027", "Optimization — caching, model distillation, payer-portal direct integrations"),
    ]
    x_step = Inches(2.95)
    x0 = Inches(0.9)
    for i, (when, what) in enumerate(milestones):
        x = x0 + i * x_step
        # Marker.
        m = s.shapes.add_shape(MSO_SHAPE.OVAL, x, Inches(1.55), Inches(0.4), Inches(0.4))
        m.fill.solid()
        m.fill.fore_color.rgb = TEAL
        m.line.fill.background()
        # Card.
        add_rect(s, x - Inches(0.4), Inches(2.2), Inches(3.4), Inches(2.6), MIST)
        add_text(s, x - Inches(0.2), Inches(2.35), Inches(3.0), Inches(0.5),
                 when, size=18, bold=True, color=NAVY, align=PP_ALIGN.CENTER)
        add_text(s, x - Inches(0.2), Inches(2.9), Inches(3.0), Inches(1.8),
                 what, size=13, color=INK, align=PP_ALIGN.CENTER)

    # Bottom: ask.
    add_rect(s, Inches(0.6), Inches(5.4), Inches(12.1), Inches(1.5), NAVY)
    add_text(s, Inches(0.85), Inches(5.55), Inches(11.6), Inches(0.5),
             "What we need from you", size=18, bold=True, color=WHITE)
    add_text(s, Inches(0.85), Inches(6.05), Inches(11.6), Inches(0.8),
             "Two pilot clinics for Q4 2026   ·   clearinghouse sandbox credentials   ·   security review of the dev environment   ·   sign-off on the constitution",
             size=14, color=WHITE)

    add_footer(s, 10, total)


def slide_thank_you(total):
    s = prs.slides.add_slide(BLANK)
    add_rect(s, 0, 0, SW, SH, NAVY)
    add_rect(s, 0, Inches(0.8), SW, Inches(0.06), TEAL)
    add_rect(s, 0, SH - Inches(0.06), SW, Inches(0.06), CORAL)
    add_text(s, Inches(0.8), Inches(2.4), Inches(11.7), Inches(1.2),
             "Thank you", size=72, bold=True, color=WHITE)
    add_text(s, Inches(0.8), Inches(3.6), Inches(11.7), Inches(0.6),
             "Questions, concerns, and pilot-clinic introductions welcome.",
             size=20, color=TEAL)
    add_text(s, Inches(0.8), Inches(5.4), Inches(11.7), Inches(0.5),
             "authpilot.example.com  ·  contact@authpilot.example.com",
             size=14, color=WHITE)


# ---- Build ------------------------------------------------------------------

def main():
    total = 11
    slide_cover()
    slide_problem(total)
    slide_what_it_does(total)
    slide_workflow(total)
    slide_personas(total)
    slide_architecture(total)
    slide_ai_safety(total)
    slide_security(total)
    slide_metrics(total)
    slide_rollout(total)
    slide_thank_you(total)

    out = Path("docs/AuthPilot-Presentation.pptx")
    out.parent.mkdir(parents=True, exist_ok=True)
    prs.save(out)
    print(f"Wrote {out} ({out.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
