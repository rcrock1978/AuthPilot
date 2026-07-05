interface PayerRuleSearchResponse {
  payer_id: string;
  plan_id: string;
  cpt_code: string;
  pa_required: boolean;
  document_checklist: { code: string; label: string; optional: boolean }[];
  medical_necessity_criteria: string;
  submission_method: "clearinghouse_rest" | "fax";
  turnaround_days: number | null;
  version: number;
  status: "active" | "pending_approval" | "archived";
}

export async function searchPayerRules(params: {
  payerId: string;
  planId: string;
  cptCode: string;
  status?: string;
  token: string;
}): Promise<PayerRuleSearchResponse[]> {
  const qs = new URLSearchParams({
    payer_id: params.payerId,
    plan_id: params.planId,
    cpt_code: params.cptCode,
  });
  if (params.status) qs.set("status", params.status);
  const res = await fetch(`/api/v1/payer-rules?${qs.toString()}`, {
    headers: { Authorization: `Bearer ${params.token}` },
    cache: "no-store",
  });
  if (!res.ok) {
    throw new Error(`payer-rules search failed: ${res.status}`);
  }
  return res.json();
}
