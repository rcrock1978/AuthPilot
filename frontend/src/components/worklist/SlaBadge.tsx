interface SlaBadgeProps {
  state: "on_track" | "warn" | "breach";
}

export function SlaBadge({ state }: SlaBadgeProps) {
  const classes =
    state === "breach"
      ? "bg-destructive/10 text-destructive"
      : state === "warn"
      ? "bg-warning/10 text-warning-foreground"
      : "bg-muted text-muted-foreground";
  return (
    <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium ${classes}`}>
      {state}
    </span>
  );
}
