"use client";

import { useEffect, useState } from "react";
import { PayerRuleCard } from "@/components/payer-rules/PayerRuleCard";
import { searchPayerRules } from "@/lib/api/payer-rules";
import { Input } from "@/components/ui/input";
import { Button } from "@/components/ui/button";

export default function PayerRulesPage() {
  const [payerId, setPayerId] = useState("BCBS");
  const [planId, setPlanId] = useState("PPO-GOLD");
  const [cptCode, setCptCode] = useState("73721");
  const [token, setToken] = useState<string>("");
  const [rules, setRules] = useState<any[] | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (typeof window !== "undefined") {
      const fromEnv = (window as any).__AUTH_TOKEN__;
      if (fromEnv) setToken(fromEnv);
    }
  }, []);

  async function onSearch() {
    setLoading(true);
    try {
      const out = await searchPayerRules({ payerId, planId, cptCode, token });
      setRules(out);
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-6">
      <h1 className="text-2xl font-semibold">Payer rule library</h1>
      <div className="grid grid-cols-1 gap-3 md:grid-cols-4">
        <Input value={payerId} onChange={(e) => setPayerId(e.target.value)} placeholder="Payer ID" />
        <Input value={planId} onChange={(e) => setPlanId(e.target.value)} placeholder="Plan ID" />
        <Input value={cptCode} onChange={(e) => setCptCode(e.target.value)} placeholder="CPT code" />
        <Button onClick={onSearch} disabled={loading}>
          {loading ? "Searching…" : "Search"}
        </Button>
      </div>
      <div className="space-y-3">
        {rules === null && <p className="text-sm text-muted-foreground">Search a payer plan to see requirements.</p>}
        {rules?.length === 0 && <p className="text-sm text-muted-foreground">No matching active rules.</p>}
        {rules?.map((r) => <PayerRuleCard key={`${r.payer_id}-${r.plan_id}-${r.cpt_code}-${r.version}`} rule={r} />)}
      </div>
    </main>
  );
}
