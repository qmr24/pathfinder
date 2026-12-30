"use client";

import { useCallback, useEffect, useState } from "react";
import { getJson, messageOf } from "@/lib/client/api";

export const inputClass = "mt-1 w-full rounded border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900";
export const labelClass = "block text-xs font-medium text-gray-700";
export const primaryButton = "rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white hover:bg-navy-900 disabled:opacity-50";
export const secondaryButton = "rounded border border-gray-300 px-3 py-2 text-xs font-medium text-navy-800 hover:bg-gray-50 disabled:opacity-50";
export const dangerButton = "rounded border border-red-300 px-3 py-2 text-xs font-medium text-red-700 hover:bg-red-50 disabled:opacity-50";

/** Loads JSON and keeps track of the loading and failure states. */
export function useLoad<T>(url: string | null) {
  const [data, setData] = useState<T | null>(null);
  const [error, setError] = useState("");
  const [version, setVersion] = useState(0);
  const [loadedUrl, setLoadedUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!url) return;
    let current = true;
    getJson<T>(url)
      .then((loaded) => { if (current) { setData(loaded); setError(""); setLoadedUrl(url); } })
      .catch((reason) => { if (current) { setError(messageOf(reason)); setData(null); setLoadedUrl(url); } });
    return () => { current = false; };
  }, [url, version]);

  const reload = useCallback(() => setVersion((value) => value + 1), []);
  const fresh = loadedUrl === url;
  return { data: fresh ? data : null, error: fresh ? error : "", loading: Boolean(url) && !fresh, reload };
}

export function LoadState({ loading, error, onRetry, what }: { loading: boolean; error: string; onRetry: () => void; what: string }) {
  if (loading) return <p role="status" className="py-4 text-sm text-gray-600">Loading {what}…</p>;
  if (!error) return null;
  return <div role="alert" className="my-3 flex flex-wrap items-center gap-3 rounded border border-red-200 bg-red-50 p-3 text-sm text-red-700">
    <span>{error}</span>
    <button type="button" className={dangerButton} onClick={onRetry}>Try again</button>
  </div>;
}

export type Feedback = { text: string; failed: boolean } | null;

/** Runs one action at a time and keeps its outcome for display. */
export function useAction() {
  const [busy, setBusy] = useState(false);
  const [feedback, setFeedback] = useState<Feedback>(null);
  async function run(action: () => Promise<string>) {
    setBusy(true);
    setFeedback(null);
    try {
      const text = await action();
      setFeedback(text ? { text, failed: false } : null);
    } catch (error) {
      setFeedback({ text: messageOf(error), failed: true });
    } finally {
      setBusy(false);
    }
  }
  return { busy, feedback, run };
}

export function Notice({ feedback }: { feedback: Feedback }) {
  if (!feedback) return null;
  return <p role={feedback.failed ? "alert" : "status"} className={`mt-3 rounded border p-3 text-sm ${feedback.failed ? "border-red-200 bg-red-50 text-red-700" : "border-green-200 bg-green-50 text-green-800"}`}>{feedback.text}</p>;
}
