"use client";

import { useEffect, useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";

interface Notification {
  id: string;
  category: string;
  subject: string;
  body: string;
  sent_at: string;
  read_at: string | null;
}

export default function NotificationsPage() {
  const [items, setItems] = useState<Notification[]>([]);
  const [token, setToken] = useState<string>("");

  useEffect(() => {
    if (typeof window !== "undefined") {
      const t = (window as any).__AUTH_TOKEN__;
      if (t) setToken(t);
    }
  }, []);

  useEffect(() => {
    if (!token) return;
    fetch(`/api/v1/notifications`, {
      headers: { Authorization: `Bearer ${token}` },
      cache: "no-store",
    })
      .then((r) => r.json())
      .then(setItems);
  }, [token]);

  return (
    <main className="mx-auto max-w-3xl space-y-4 p-6">
      <h1 className="text-2xl font-semibold">Notifications</h1>
      {items.length === 0 && <p className="text-sm text-muted-foreground">No notifications.</p>}
      {items.map((n) => (
        <Card key={n.id} className={n.read_at ? "opacity-60" : ""}>
          <CardHeader>
            <CardTitle className="text-sm font-medium">{n.subject}</CardTitle>
          </CardHeader>
          <CardContent>
            <p className="text-sm">{n.body}</p>
            <p className="mt-2 text-xs text-muted-foreground">{n.category} · {n.sent_at}</p>
          </CardContent>
        </Card>
      ))}
    </main>
  );
}
