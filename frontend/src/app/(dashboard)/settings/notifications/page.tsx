"use client";

import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Switch } from "@/components/ui/switch";

const CATEGORIES = [
  "sla_warning",
  "sla_breach",
  "status_change",
  "gap_blocked",
  "appeal_prompt",
  "rule_pending_approval",
];

export default function NotificationPrefsPage() {
  const [prefs, setPrefs] = useState<Record<string, { email: boolean; inApp: boolean }>>({});
  const [token, setToken] = useState<string>("");

  useEffect(() => {
    if (typeof window !== "undefined") {
      const t = (window as any).__AUTH_TOKEN__;
      if (t) setToken(t);
    }
  }, []);

  async function save() {
    const body = CATEGORIES.map((c) => ({
      category: c,
      email_enabled: prefs[c]?.email ?? true,
      in_app_enabled: prefs[c]?.inApp ?? true,
    }));
    await fetch(`/api/v1/notifications/preferences`, {
      method: "PUT",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify(body),
    });
  }

  return (
    <main className="mx-auto max-w-3xl space-y-4 p-6">
      <h1 className="text-2xl font-semibold">Notification preferences</h1>
      <Card>
        <CardHeader>
          <CardTitle>Per-category</CardTitle>
        </CardHeader>
        <CardContent className="space-y-3">
          {CATEGORIES.map((c) => (
            <div key={c} className="flex items-center justify-between">
              <span className="text-sm">{c}</span>
              <div className="flex items-center gap-4">
                <label className="flex items-center gap-2 text-sm">
                  <Switch
                    checked={prefs[c]?.inApp ?? true}
                    onCheckedChange={(v) => setPrefs({ ...prefs, [c]: { ...(prefs[c] ?? { email: true, inApp: true }), inApp: v } })}
                  />
                  in-app
                </label>
                <label className="flex items-center gap-2 text-sm">
                  <Switch
                    checked={prefs[c]?.email ?? true}
                    onCheckedChange={(v) => setPrefs({ ...prefs, [c]: { ...(prefs[c] ?? { email: true, inApp: true }), email: v } })}
                  />
                  email
                </label>
              </div>
            </div>
          ))}
        </CardContent>
      </Card>
      <button
        onClick={save}
        className="inline-flex h-10 items-center justify-center rounded-md bg-primary px-4 text-sm font-medium text-primary-foreground"
      >
        Save
      </button>
    </main>
  );
}
