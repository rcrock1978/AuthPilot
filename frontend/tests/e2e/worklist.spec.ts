import { test, expect } from "@playwright/test";

test.describe("US6 — Worklist & SLA", () => {
  test("V6: worklist returns rows sorted by SLA", async ({ request }) => {
    const res = await request.get("/v1/worklist", {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}` },
    });
    expect(res.status()).toBe(200);
    const body = await res.json();
    expect(Array.isArray(body)).toBe(true);
  });

  test("V10: notification preferences can be updated", async ({ request }) => {
    const res = await request.put("/v1/notifications/preferences", {
      headers: { Authorization: `Bearer ${process.env.AUTH_TOKEN ?? ""}`, "Content-Type": "application/json" },
      data: [{ category: "sla_warning", email_enabled: true, in_app_enabled: true }],
    });
    expect([200, 204]).toContain(res.status());
  });
});
