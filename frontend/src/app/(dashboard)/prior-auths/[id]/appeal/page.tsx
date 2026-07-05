"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { AppealEditor } from "@/components/appeal/AppealEditor";

export default function AppealPage() {
  const params = useParams<{ id: string }>();
  const [appeal, setAppeal] = useState<any | null>(null);
  const [token, setToken] = useState<string>("");

  useEffect(() => {
    if (typeof window !== "undefined") {
      const t = (window as any).__AUTH_TOKEN__;
      if (t) setToken(t);
    }
  }, []);

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-6">
      <h1 className="text-2xl font-semibold">Appeal — PA {params?.id}</h1>
      <Card>
        <CardHeader>
          <CardTitle>Draft appeal</CardTitle>
        </CardHeader>
        <CardContent>
          <AppealEditor paId={params?.id ?? ""} token={token} onUpdate={setAppeal} />
          {appeal && <pre className="mt-4 whitespace-pre-wrap text-sm">{appeal.draft_letter}</pre>}
        </CardContent>
      </Card>
    </main>
  );
}
