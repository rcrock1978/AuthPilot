"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

export function AppealEditor({ paId, token, onUpdate }: {
  paId: string;
  token: string;
  onUpdate: (a: unknown) => void;
}) {
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);

  async function generate() {
    setBusy(true);
    try {
      const res = await fetch(`/api/v1/prior-auths/${paId}/appeal`, {
        method: "POST",
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
        body: JSON.stringify({ denial_reason: reason, submit: false }),
      });
      if (res.ok) onUpdate(await res.json());
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="space-y-3">
      <Input
        value={reason}
        onChange={(e) => setReason(e.target.value)}
        placeholder="Denial reason (verbatim from payer)"
      />
      <Button onClick={generate} disabled={busy || !reason}>
        {busy ? "Drafting…" : "Draft appeal"}
      </Button>
    </div>
  );
}
