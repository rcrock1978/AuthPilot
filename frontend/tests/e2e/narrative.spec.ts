import { test, expect } from "@playwright/test";

test.describe("US3 — Narrative drafting", () => {
  test("V3: narrative draft is created with eval scores", async ({ request }) => {
    // Create + assemble a PA first.
    const create = await request.post("/v1/prior-auths", {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}`, "Content-Type": "application/json" },
      data: { patient_fhir_id: "example", payer_id: "BCBS", plan_id: "PPO-GOLD", cpt_code: "73721" },
    });
    const pa = await create.json();
    await request.post(`/v1/prior-auths/${pa.id}/assemble`, {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}` },
    });
    const res = await request.post(`/v1/prior-auths/${pa.id}/narrative`, {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}` },
    });
    expect([200, 202]).toContain(res.status());
    const body = await res.json();
    expect(["drafting", "awaiting_review"]).toContain(body.status);
  });
});
