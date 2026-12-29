"use client";

import { useEffect, useState } from "react";

type Examination = { id: string; title: string; startsAt: string; maxMarks: number; status: string };
type Result = { id: string; studentEmail: string; marksObtained: number; maxMarks: number; grade: string | null; status: string };

async function csrfHeaders() {
  const response = await fetch("/api/auth/csrf", { cache: "no-store" });
  const csrf = await response.json();
  if (!response.ok || !csrf.token || !csrf.headerName) throw new Error("Could not obtain a security token.");
  return { "Content-Type": "application/json", [csrf.headerName]: csrf.token };
}

export default function AdminExaminationResults() {
  const [exams, setExams] = useState<Examination[]>([]);
  const [examId, setExamId] = useState("");
  const [results, setResults] = useState<Result[]>([]);
  const [title, setTitle] = useState("");
  const [startsAt, setStartsAt] = useState("");
  const [endsAt, setEndsAt] = useState("");
  const [venue, setVenue] = useState("");
  const [capacity, setCapacity] = useState("100");
  const [maxMarks, setMaxMarks] = useState("100");
  const [studentEmail, setStudentEmail] = useState("");
  const [marks, setMarks] = useState("");
  const [grade, setGrade] = useState("");
  const [message, setMessage] = useState("");
  const [saving, setSaving] = useState(false);

  async function loadExams() {
    const response = await fetch("/api/admin/examinations", { cache: "no-store" });
    if (!response.ok) throw new Error();
    const loaded = (await response.json()) as Examination[];
    setExams(loaded);
    if (!examId && loaded.length) setExamId(loaded[0].id);
  }

  async function loadResults(id: string) {
    if (!id) { setResults([]); return; }
    const response = await fetch(`/api/admin/examinations/${id}/results`, { cache: "no-store" });
    if (!response.ok) throw new Error();
    setResults(await response.json());
  }

  useEffect(() => { void loadExams().catch(() => setMessage("Unable to load examinations.")); }, []);
  useEffect(() => { void loadResults(examId).catch(() => setMessage("Unable to load examination results.")); }, [examId]);

  async function createExam(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      const response = await fetch("/api/admin/examinations", {
        method: "POST", headers: await csrfHeaders(),
        body: JSON.stringify({ title, startsAt: new Date(startsAt).toISOString(), endsAt: new Date(endsAt).toISOString(), venue, capacity: Number(capacity), maxMarks: Number(maxMarks) }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to create examination.");
      setTitle(""); setMessage("Examination created."); await loadExams(); setExamId(result.id);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to create examination.");
    } finally { setSaving(false); }
  }

  async function saveResult(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!examId) return;
    setSaving(true); setMessage("");
    try {
      const response = await fetch(`/api/admin/examinations/${examId}/results`, {
        method: "POST", headers: await csrfHeaders(),
        body: JSON.stringify({ studentEmail, marksObtained: Number(marks), grade, publish: true }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to save result.");
      setMessage("Result saved and published."); setStudentEmail(""); setMarks(""); setGrade(""); await loadResults(examId);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to save result.");
    } finally { setSaving(false); }
  }

  async function unpublish(result: Result) {
    setSaving(true); setMessage("");
    try {
      const response = await fetch(`/api/admin/examinations/${examId}/results`, {
        method: "POST", headers: await csrfHeaders(),
        body: JSON.stringify({ studentEmail: result.studentEmail, marksObtained: result.marksObtained, grade: result.grade, publish: false }),
      });
      const body = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(body.message || "Unable to unpublish result.");
      setMessage("Result unpublished."); await loadResults(examId);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to unpublish result.");
    } finally { setSaving(false); }
  }

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Term examinations</h2>
    <form onSubmit={createExam} className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
      <input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="Examination title" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required type="datetime-local" value={startsAt} onChange={(event) => setStartsAt(event.target.value)} aria-label="Starts at" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required type="datetime-local" value={endsAt} onChange={(event) => setEndsAt(event.target.value)} aria-label="Ends at" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required maxLength={255} value={venue} onChange={(event) => setVenue(event.target.value)} placeholder="Venue" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required type="number" min={1} value={capacity} onChange={(event) => setCapacity(event.target.value)} aria-label="Capacity" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required type="number" min={1} value={maxMarks} onChange={(event) => setMaxMarks(event.target.value)} aria-label="Maximum marks" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <button disabled={saving} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">Create examination</button>
    </form>
    <div className="mt-6 border-t border-gray-100 pt-5">
      <label htmlFor="exam-select" className="mb-2 block text-sm font-medium text-gray-700">Manage results</label>
      <select id="exam-select" value={examId} onChange={(event) => setExamId(event.target.value)} className="w-full rounded border border-gray-300 px-3 py-2 text-sm sm:max-w-md">
        {exams.map((exam) => <option key={exam.id} value={exam.id}>{exam.title} · max {exam.maxMarks}</option>)}
      </select>
      {examId && <form onSubmit={saveResult} className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <input required type="email" value={studentEmail} onChange={(event) => setStudentEmail(event.target.value)} placeholder="Student account email" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <input required type="number" min={0} max={exams.find((exam) => exam.id === examId)?.maxMarks} step="0.01" value={marks} onChange={(event) => setMarks(event.target.value)} placeholder="Marks" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <input maxLength={20} value={grade} onChange={(event) => setGrade(event.target.value)} placeholder="Grade" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <button disabled={saving} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">Save and publish</button>
      </form>}
      {message && <p role="status" className="mt-3 text-sm text-gray-600">{message}</p>}
      <div className="mt-4 divide-y divide-gray-100">
        {results.map((result) => <div key={result.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
          <span>{result.studentEmail} — {result.marksObtained}/{result.maxMarks} · {result.grade ?? "—"} <span className="text-xs text-gray-500">{result.status}</span></span>
          {result.status === "PUBLISHED" && <button type="button" disabled={saving} onClick={() => void unpublish(result)} className="rounded border border-gray-300 px-3 py-1.5 text-xs text-navy-800">Unpublish</button>}
        </div>)}
        {examId && results.length === 0 && <p className="py-3 text-sm text-gray-500">No results have been entered for this examination.</p>}
      </div>
    </div>
  </section>;
}
