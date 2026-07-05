import { test, expect } from "@playwright/test";

test.describe("US5 — Appeal drafting", () => {
  test("V5: appeal draft addresses the denial reason", async ({ request }) => {
    const create = await request.post("/v1/prior-auths", {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}`, "Content-Type": "application/json" },
      data: { patient_fhir_id: "example", payer_id: "BCBS", plan_id: "PPO-GOLD", cpt_code: "73721" },
    });
    const pa = await create.json();
    const res = await request.post(`/v1/prior-auths/${pa.id}/appeal`, {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}`, "Content-Type": "application/json" },
      data: { denial_reason: "Insufficient clinical justification", submit: false },
    });
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(body.draft_letter).toContain("Insufficient clinical justification");
  });
});
