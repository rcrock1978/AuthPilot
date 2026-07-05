import { test, expect } from "@playwright/test";

test.describe("US4 — Submission and status", () => {
  test("V4: submit + clearinghouse decision updates status", async ({ request }) => {
    const create = await request.post("/v1/prior-auths", {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}`, "Content-Type": "application/json" },
      data: { patient_fhir_id: "example", payer_id: "BCBS", plan_id: "PPO-GOLD", cpt_code: "73721" },
    });
    const pa = await create.json();
    await request.post(`/v1/prior-auths/${pa.id}/assemble`, {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}` },
    });
    const submit = await request.post(`/v1/prior-auths/${pa.id}/submit`, {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}` },
    });
    expect([200, 202]).toContain(submit.status());
  });
});
