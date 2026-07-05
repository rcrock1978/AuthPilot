interface WorklistRowProps {
  row: {
    payer_id: string;
    cpt_code: string;
    status: string;
    age_days: number;
    sla_state: "on_track" | "warn" | "breach";
    sla_remaining_days: number;
  };
}

export function WorklistRow({ row }: WorklistRowProps) {
  const slaClass =
    row.sla_state === "breach"
      ? "bg-destructive/10 text-destructive"
      : row.sla_state === "warn"
      ? "bg-warning/10 text-warning-foreground"
      : "bg-muted text-muted-foreground";
  return (
    <tr className="border-b last:border-0">
      <td className="px-3 py-2">{row.payer_id}</td>
      <td className="px-3 py-2 font-mono text-xs">{row.cpt_code}</td>
      <td className="px-3 py-2">{row.status}</td>
      <td className="px-3 py-2">{row.age_days}d</td>
      <td className={`px-3 py-2 ${slaClass}`}>{row.sla_state}</td>
      <td className="px-3 py-2">{row.sla_remaining_days}d</td>
    </tr>
  );
}
