"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

interface Narrative {
  id: string;
  draft_text: string | null;
  cited_chunks: { chunk_id: string; source: string; score: number }[];
}

export function NarrativeEditor({ narrative, token, onUpdate }: {
  narrative: Narrative;
  token: string;
  onUpdate: (n: Narrative) => void;
}) {
  const [text, setText] = useState(narrative.draft_text ?? "");

  async function decide(decision: "approved" | "rejected" | "revise") {
    const res = await fetch(`/api/v1/narratives/${narrative.id}/decision`, {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
      body: JSON.stringify({ decision, edited_text: text }),
    });
    if (res.ok) onUpdate({ ...narrative, draft_text: text });
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>Draft</CardTitle>
      </CardHeader>
      <CardContent className="space-y-3">
        <textarea
          value={text}
          onChange={(e) => setText(e.target.value)}
          className="min-h-[400px] w-full rounded-md border border-input bg-background p-3 text-sm"
        />
        <div className="flex gap-2">
          <Button onClick={() => decide("approved")}>Approve</Button>
          <Button onClick={() => decide("revise")} variant="secondary">Request revision</Button>
          <Button onClick={() => decide("rejected")} variant="destructive">Reject</Button>
        </div>
      </CardContent>
    </Card>
  );
}
