"use client";

import { cloneElement, ReactElement, ReactNode, useCallback, useEffect, useId, useState } from "react";
import { getJson, messageOf } from "@/lib/client/api";

export const inputClass = "control";
export const labelClass = "block text-sm font-medium text-slate-800";
export const sectionClass = "card mt-6";
export const primaryButton = "btn-primary";
export const secondaryButton = "btn-secondary";
export const dangerButton = "btn-danger";

const tones = {
  blue: "bg-navy-100 text-navy-800",
  green: "bg-green-100 text-green-900",
  amber: "bg-amber-100 text-amber-900",
  red: "bg-red-100 text-red-800",
  grey: "bg-slate-100 text-slate-700",
};
export function Badge({ tone = "blue", children }: { tone?: keyof typeof tones; children: ReactNode }) {
  return <span className={`badge ${tones[tone]}`}>{children}</span>;
}

export function StatCard({ label, value, hint }: { label: string; value: ReactNode; hint?: ReactNode }) {
  return <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-card">
    <p className="text-sm text-slate-600">{label}</p>
    <p className="mt-1 text-2xl font-semibold text-navy-900">{value}</p>
    {hint && <p className="mt-1 text-xs text-slate-600">{hint}</p>}
  </div>;
}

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

type ControlProps = { id?: string; required?: boolean; "aria-describedby"?: string; "aria-invalid"?: boolean };

/**
 * A labelled input with an explanation and, when the browser rejects the value, the reason
 * beside it. The explanation stays outside the label so the field keeps a short name.
 */
export function Field({ label, hint, className = "", children }: { label: string; hint?: ReactNode; className?: string; children: ReactElement<ControlProps> }) {
  const id = useId();
  const [problem, setProblem] = useState("");
  const required = Boolean(children.props.required);
  const describedBy = [hint ? `${id}-hint` : "", problem ? `${id}-problem` : ""].join(" ").trim();

  return <div className={`min-w-0 ${className}`}
    onInvalidCapture={(event) => setProblem((event.target as HTMLInputElement).validationMessage)}
    onChangeCapture={() => setProblem("")}>
    <div className="flex items-baseline gap-1">
      <label htmlFor={id} className={labelClass}>{label}</label>
      <span aria-hidden="true" className={required ? "text-sm font-bold text-red-700" : "text-sm text-gray-600"}>{required ? "*" : "(optional)"}</span>
    </div>
    {cloneElement(children, { id, "aria-describedby": describedBy || undefined, "aria-invalid": problem ? true : undefined })}
    {hint && <p id={`${id}-hint`} className="mt-1 text-sm text-gray-600">{hint}</p>}
    {problem && <p id={`${id}-problem`} className="mt-1 text-sm font-medium text-red-700">{problem}</p>}
  </div>;
}

export function RequiredNote() {
  return <p className="mt-2 text-sm text-gray-600">Fields marked <span className="font-bold text-red-700">*</span> are required.</p>;
}

export function SearchBox({ label, value, onChange, placeholder }: { label: string; value: string; onChange: (value: string) => void; placeholder: string }) {
  return <input type="search" aria-label={label} value={value} onChange={(event) => onChange(event.target.value)} placeholder={placeholder} maxLength={100} className="control sm:max-w-sm" />;
}

/** Case-insensitive "does any of these contain the search text". */
export const matches = (query: string, ...values: (string | null | undefined)[]) =>
  values.join(" ").toLowerCase().includes(query.trim().toLowerCase());
