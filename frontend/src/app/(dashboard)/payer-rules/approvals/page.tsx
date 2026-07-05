"use client";

import { useEffect, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

interface PendingChange {
  id: string;
  payer_id: string;
  plan_id: string;
  cpt_code: string;
  risk_class: "low" | "high";
  diff: Record<string, unknown>;
  received_at: string;
}

export default function RuleApprovalsPage() {
  const [items, setItems] = useState<PendingChange[]>([]);
  const [token, setToken] = useState<string>("");
  const [busyId, setBusyId] = useState<string | null>(null);

  useEffect(() => {
    if (typeof window !== "undefined") {
      const fromEnv = (window as any).__AUTH_TOKEN__;
      if (fromEnv) setToken(fromEnv);
    }
  }, []);

  async function load() {
    const res = await fetch(`/api/v1/payer-rules?status=pending_approval`, {
      headers: { Authorization: `Bearer ${token}` },
      cache: "no-store",
    });
    if (res.ok) setItems(await res.json());
  }

  async function decide(id: string, decision: "approved" | "rejected") {
    setBusyId(id);
    try {
      await fetch(`/api/v1/payer-rules/${id}/approvals`, {
        method: "POST",
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
        body: JSON.stringify({ decision }),
      });
      await load();
    } finally {
      setBusyId(null);
    }
  }

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-6">
      <h1 className="text-2xl font-semibold">Payer rule approvals</h1>
      <Button onClick={load}>Refresh</Button>
      <div className="space-y-3">
        {items.length === 0 && <p className="text-sm text-muted-foreground">No rules awaiting approval.</p>}
        {items.map((it) => (
          <Card key={it.id}>
            <CardHeader>
              <CardTitle>
                {it.payer_id} · {it.plan_id} · CPT {it.cpt_code}
              </CardTitle>
            </CardHeader>
            <CardContent className="flex items-center justify-between gap-3">
              <pre className="max-w-xl overflow-x-auto rounded bg-muted p-2 text-xs">
                {JSON.stringify(it.diff, null, 2)}
              </pre>
              <div className="flex gap-2">
                <Button onClick={() => decide(it.id, "approved")} disabled={busyId === it.id}>
                  Approve
                </Button>
                <Button onClick={() => decide(it.id, "rejected")} disabled={busyId === it.id} variant="destructive">
                  Reject
                </Button>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>
    </main>
  );
}
