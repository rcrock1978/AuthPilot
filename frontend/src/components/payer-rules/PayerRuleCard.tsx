"use client";

import { Card, CardHeader, CardTitle, CardContent } from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";

interface PayerRuleCardProps {
  rule: {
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
  };
}

export function PayerRuleCard({ rule }: PayerRuleCardProps) {
  return (
    <Card className="border-border">
      <CardHeader className="flex flex-row items-start justify-between gap-2">
        <div>
          <CardTitle className="text-lg">
            {rule.payer_id} · {rule.plan_id} · CPT {rule.cpt_code}
          </CardTitle>
          <p className="text-sm text-muted-foreground">v{rule.version}</p>
        </div>
        <div className="flex gap-2">
          <Badge variant={rule.pa_required ? "default" : "secondary"}>
            {rule.pa_required ? "PA required" : "No PA"}
          </Badge>
          <Badge variant="outline">{rule.submission_method}</Badge>
        </div>
      </CardHeader>
      <CardContent>
        <p className="mb-2 text-sm font-medium">Document checklist</p>
        <ul className="mb-4 list-disc pl-5 text-sm">
          {rule.document_checklist.map((item) => (
            <li key={item.code}>
              {item.label}
              {item.optional ? <span className="text-muted-foreground"> (optional)</span> : null}
            </li>
          ))}
        </ul>
        <p className="mb-1 text-sm font-medium">Medical necessity</p>
        <p className="whitespace-pre-line text-sm text-muted-foreground">
          {rule.medical_necessity_criteria}
        </p>
        {rule.turnaround_days != null && (
          <p className="mt-3 text-sm text-muted-foreground">
            Payer turnaround: {rule.turnaround_days} days
          </p>
        )}
      </CardContent>
    </Card>
  );
}
