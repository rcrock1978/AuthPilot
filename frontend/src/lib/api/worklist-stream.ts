interface WorklistStreamOptions {
  onUpdate: (row: unknown) => void;
  onError?: (err: unknown) => void;
}

export function openWorklistStream({ onUpdate, onError }: WorklistStreamOptions): () => void {
  const url = `/api/v1/worklist/stream`;
  const es = new EventSource(url, { withCredentials: false });
  es.addEventListener("pa.updated", (e) => onUpdate(JSON.parse((e as MessageEvent).data)));
  es.onerror = (e) => onError?.(e);
  return () => es.close();
}
