"use client";

import { useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { PacketGapList } from "@/components/packet/PacketGapList";
import { getPacket } from "@/lib/api/prior-auths";

export default function PriorAuthDetailPage() {
  const params = useParams<{ id: string }>();
  const [packet, setPacket] = useState<any | null>(null);
  const [token, setToken] = useState<string>("");

  useEffect(() => {
    if (typeof window !== "undefined") {
      const t = (window as any).__AUTH_TOKEN__;
      if (t) setToken(t);
    }
  }, []);

  useEffect(() => {
    if (token && params?.id) getPacket(params.id, token).then(setPacket);
  }, [token, params]);

  return (
    <main className="mx-auto max-w-5xl space-y-6 p-6">
      <h1 className="text-2xl font-semibold">Prior auth {params?.id}</h1>
      <Card>
        <CardHeader>
          <CardTitle>Packet</CardTitle>
        </CardHeader>
        <CardContent>
          {packet === null && <p className="text-sm text-muted-foreground">No packet assembled yet.</p>}
          {packet && (
            <>
              <p className="mb-3 text-sm">Status: <strong>{packet.gap_status}</strong></p>
              {packet.gap_status !== "none" && <PacketGapList gaps={packet.gap_report ?? []} />}
            </>
          )}
        </CardContent>
      </Card>
    </main>
  );
}
