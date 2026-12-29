"use client";

import { useEffect, useState } from "react";

type MarkRow = {
  studentProfileId: string;
  firstName: string;
  lastName: string;
  markId: string | null;
  marksObtained: number | null;
  grade: string | null;
  status: string;
};

export default function AdminAssessmentMarks({ assessmentId, maxMarks }: { assessmentId: string; maxMarks: number }) {
  const [rows, setRows] = useState<MarkRow[]>([]);
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  async function load() {
    const response = await fetch(`/api/admin/assessments/${assessmentId}/marks`, { cache: "no-store" });
    if (!response.ok) throw new Error();
    setRows(await response.json());
  }

  useEffect(() => { void load().catch(() => setMessage("Unable to load the enrolled student roster.")); }, [assessmentId]);

  async function save(row: MarkRow, form: HTMLFormElement) {
    const formData = new FormData(form);
    setBusy(true);
    setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(`/api/admin/assessments/${assessmentId}/marks/${row.studentProfileId}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ marksObtained: Number(formData.get("marks")), grade: formData.get("grade"), remarks: formData.get("remarks") }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to save mark.");
      setMessage("Draft mark saved.");
      await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to save mark.");
    } finally {
      setBusy(false);
    }
  }

  async function publish(published: boolean) {
    setBusy(true);
    setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(`/api/admin/assessments/${assessmentId}/publication`, {
        method: "PUT", headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ published }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to update publication.");
      setMessage(published ? `Published ${result.updatedCount} marks.` : `Unpublished ${result.updatedCount} marks.`);
      await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to update publication.");
    } finally {
      setBusy(false);
    }
  }

  return <div className="mt-4 rounded-lg bg-gray-50 p-4">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <p className="text-sm font-medium text-navy-900">Enrolled students · maximum {maxMarks}</p>
      <div className="flex gap-2">
        <button type="button" disabled={busy || rows.length === 0} onClick={() => void publish(true)} className="rounded bg-navy-800 px-3 py-1.5 text-xs font-medium text-white disabled:opacity-50">Publish marks</button>
        <button type="button" disabled={busy || rows.length === 0} onClick={() => void publish(false)} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-gray-700 disabled:opacity-50">Unpublish</button>
      </div>
    </div>
    {message && <p role="status" className="mt-2 text-xs text-gray-600">{message}</p>}
    <div className="mt-3 space-y-3">
      {rows.map((row) => <form key={row.studentProfileId} onSubmit={(event) => { event.preventDefault(); void save(row, event.currentTarget); }} className="grid gap-2 border-t border-gray-200 pt-3 sm:grid-cols-[1fr_100px_90px_1fr_auto] sm:items-center">
        <span className="text-sm text-gray-700">{row.firstName} {row.lastName}</span>
        <input name="marks" required type="number" min="0" max={maxMarks} step="0.01" defaultValue={row.marksObtained ?? ""} placeholder="Marks" className="rounded border border-gray-300 px-2 py-1.5 text-sm" />
        <input name="grade" maxLength={20} defaultValue={row.grade ?? ""} placeholder="Grade" className="rounded border border-gray-300 px-2 py-1.5 text-sm" />
        <input name="remarks" placeholder="Remarks" className="rounded border border-gray-300 px-2 py-1.5 text-sm" />
        <button disabled={busy || row.status === "PUBLISHED"} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50">Save draft</button>
        <span className="text-xs text-gray-500 sm:col-span-5">{row.status}</span>
      </form>)}
      {rows.length === 0 && <p className="text-sm text-gray-500">No active enrolments for this subject.</p>}
    </div>
  </div>;
}
