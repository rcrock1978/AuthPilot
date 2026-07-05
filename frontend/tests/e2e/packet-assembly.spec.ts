import { test, expect } from "@playwright/test";

test.describe("US2 — Packet assembly", () => {
  test("V2: assemble returns a packet with gap_status", async ({ request }) => {
    const create = await request.post("/v1/prior-auths", {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}`, "Content-Type": "application/json" },
      data: { patient_fhir_id: "example", payer_id: "BCBS", plan_id: "PPO-GOLD", cpt_code: "73721" },
    });
    expect(create.status()).toBe(201);
    const pa = await create.json();
    const res = await request.post(`/v1/prior-auths/${pa.id}/assemble`, {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}` },
    });
    expect([200, 202]).toContain(res.status());
    const body = await res.json();
    expect(["none", "has_gaps", "blocked"]).toContain(body.gap_status);
  });
});
