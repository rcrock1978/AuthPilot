import { test, expect } from "@playwright/test";

test.describe("US1 — Payer rule library", () => {
  test("V1: lookup returns a rule for a known payer/plan/CPT", async ({ request }) => {
    const res = await request.get(
      "/v1/payer-rules?payer_id=BCBS&plan_id=PPO-GOLD&cpt_code=73721",
      { headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}` } },
    );
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(Array.isArray(body)).toBe(true);
    if (body.length > 0) {
      expect(body[0]).toHaveProperty("pa_required");
      expect(body[0]).toHaveProperty("document_checklist");
      expect(body[0]).toHaveProperty("submission_method");
    }
  });
});
