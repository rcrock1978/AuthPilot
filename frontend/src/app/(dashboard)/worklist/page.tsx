"use client";

import { useEffect, useRef, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";

interface Row {
  prior_auth_id: string;
  payer_id: string;
  cpt_code: string;
  status: string;
  age_days: number;
  sla_state: "on_track" | "warn" | "breach";
  sla_remaining_days: number;
}

export default function WorklistPage() {
  const [rows, setRows] = useState<Row[]>([]);
  const [token, setToken] = useState<string>("");
  const esRef = useRef<EventSource | null>(null);

  useEffect(() => {
    if (typeof window !== "undefined") {
      const t = (window as any).__AUTH_TOKEN__;
      if (t) setToken(t);
    }
  }, []);

  useEffect(() => {
    if (!token) return;
    fetch(`/api/v1/worklist`, {
      headers: { Authorization: `Bearer ${token}` },
      cache: "no-store",
    })
      .then((r) => r.json())
      .then(setRows);

    esRef.current = new EventSource(`/api/v1/worklist/stream`);
    esRef.current.addEventListener("pa.updated", (e) => {
      const updated: Row = JSON.parse((e as MessageEvent).data);
      setRows((prev) => {
        const idx = prev.findIndex((r) => r.prior_auth_id === updated.prior_auth_id);
        if (idx >= 0) {
          const next = [...prev];
          next[idx] = updated;
          return next;
        }
        return [updated, ...prev];
      });
    });
    return () => esRef.current?.close();
  }, [token]);

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-6">
      <h1 className="text-2xl font-semibold">Worklist</h1>
      <div className="space-y-3">
        {rows.length === 0 && <p className="text-sm text-muted-foreground">No active prior authorizations.</p>}
        {rows.map((r) => (
          <Card key={r.prior_auth_id}>
            <CardHeader className="flex flex-row items-center justify-between">
              <CardTitle>{r.payer_id} · CPT {r.cpt_code}</CardTitle>
              <div className="flex gap-2">
                <Badge variant={r.sla_state === "breach" ? "destructive" : r.sla_state === "warn" ? "secondary" : "outline"}>
                  {r.sla_state}
                </Badge>
                <Badge variant="outline">{r.status}</Badge>
              </div>
            </CardHeader>
            <CardContent className="text-sm text-muted-foreground">
              {r.age_days}d old · {r.sla_remaining_days}d remaining
            </CardContent>
          </Card>
        ))}
      </div>
    </main>
  );
}
