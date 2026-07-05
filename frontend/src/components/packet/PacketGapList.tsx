interface PacketGapListProps {
  gaps: { code: string; label: string }[];
}

export function PacketGapList({ gaps }: PacketGapListProps) {
  if (gaps.length === 0) return null;
  return (
    <div className="rounded-md border border-warning/40 bg-warning/5 p-3">
      <p className="mb-2 text-sm font-medium">Missing requirements</p>
      <ul className="list-disc pl-5 text-sm">
        {gaps.map((g) => (
          <li key={g.code}>
            <span className="font-mono text-xs text-muted-foreground">{g.code}</span> · {g.label}
          </li>
        ))}
      </ul>
    </div>
  );
}
