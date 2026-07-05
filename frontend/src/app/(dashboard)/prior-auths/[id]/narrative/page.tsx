"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { NarrativeEditor } from "@/components/narrative/NarrativeEditor";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

interface Narrative {
  id: string;
  status: string;
  draft_text: string | null;
  eval_scores: { groundedness?: number; faithfulness?: number; relevance?: number };
  cited_chunks: { chunk_id: string; source: string; score: number }[];
}

export default function NarrativePage() {
  const params = useParams<{ id: string }>();
  const [narrative, setNarrative] = useState<Narrative | null>(null);
  const [token, setToken] = useState<string>("");

  useEffect(() => {
    if (typeof window !== "undefined") {
      const t = (window as any).__AUTH_TOKEN__;
      if (t) setToken(t);
    }
  }, []);

  useEffect(() => {
    if (token && params?.id) {
      fetch(`/api/v1/prior-auths/${params.id}/narrative`, {
        headers: { Authorization: `Bearer ${token}` },
        cache: "no-store",
      })
        .then((r) => (r.ok ? r.json() : null))
        .then(setNarrative);
    }
  }, [token, params]);

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-6">
      <h1 className="text-2xl font-semibold">Narrative draft</h1>
      <Card>
        <CardHeader>
          <CardTitle>Eval scores</CardTitle>
        </CardHeader>
        <CardContent>
          <ul className="space-y-1 text-sm">
            {narrative && (
              <>
                <li>groundedness: {narrative.eval_scores.groundedness?.toFixed(2) ?? "—"}</li>
                <li>faithfulness: {narrative.eval_scores.faithfulness?.toFixed(2) ?? "—"}</li>
                <li>relevance: {narrative.eval_scores.relevance?.toFixed(2) ?? "—"}</li>
              </>
            )}
          </ul>
        </CardContent>
      </Card>
      {narrative && <NarrativeEditor narrative={narrative} token={token} onUpdate={setNarrative} />}
    </main>
  );
}
