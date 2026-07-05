interface PriorAuthView {
  id: string;
  patient_fhir_id: string;
  payer_id: string;
  plan_id: string;
  cpt_code: string;
  status: string;
  version: number;
  created_at: string;
}

interface PacketView {
  id: string;
  prior_auth_id: string;
  gap_status: "none" | "has_gaps" | "blocked";
  gap_report: { code: string; label: string }[];
  assembled_at: string | null;
}

export async function listPriorAuths(token: string): Promise<PriorAuthView[]> {
  const res = await fetch(`/api/v1/prior-auths`, {
    headers: { Authorization: `Bearer ${token}` },
    cache: "no-store",
  });
  if (!res.ok) throw new Error(`prior-auths list failed: ${res.status}`);
  return res.json();
}

export async function getPacket(paId: string, token: string): Promise<PacketView | null> {
  const res = await fetch(`/api/v1/prior-auths/${paId}/packet`, {
    headers: { Authorization: `Bearer ${token}` },
    cache: "no-store",
  });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`packet fetch failed: ${res.status}`);
  return res.json();
}
