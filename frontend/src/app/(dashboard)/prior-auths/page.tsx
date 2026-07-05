"use client";

import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { listPriorAuths } from "@/lib/api/prior-auths";

export default function PriorAuthsPage() {
  const [items, setItems] = useState<any[]>([]);
  const [token, setToken] = useState<string>("");

  useEffect(() => {
    if (typeof window !== "undefined") {
      const t = (window as any).__AUTH_TOKEN__;
      if (t) setToken(t);
    }
  }, []);

  useEffect(() => {
    if (token) listPriorAuths(token).then(setItems).catch(() => setItems([]));
  }, [token]);

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-6">
      <h1 className="text-2xl font-semibold">Prior authorizations</h1>
      <div className="space-y-3">
        {items.length === 0 && <p className="text-sm text-muted-foreground">No prior authorizations yet.</p>}
        {items.map((pa) => (
          <Card key={pa.id}>
            <CardHeader>
              <CardTitle>
                {pa.payer_id} · {pa.plan_id} · CPT {pa.cpt_code}
              </CardTitle>
            </CardHeader>
            <CardContent className="flex items-center justify-between">
              <span className="text-sm text-muted-foreground">status: {pa.status}</span>
              <Button asChild>
                <a href={`/prior-auths/${pa.id}`}>Open</a>
              </Button>
            </CardContent>
          </Card>
        ))}
      </div>
    </main>
  );
}
