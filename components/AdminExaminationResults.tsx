"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { messageOf, send, toLocalInput } from "@/lib/client/api";

type Examination = { id: string; title: string; description: string | null; startsAt: string; endsAt: string; venue: string; capacity: number; maxMarks: number; status: string };
type Result = { id: string; studentEmail: string; marksObtained: number; maxMarks: number; grade: string | null; status: string };
type Student = { id: string; email: string; firstName: string; lastName: string };

const emptyExam = { title: "", startsAt: "", endsAt: "", venue: "", capacity: "100", maxMarks: "100" };
const transitions: Record<string, [string, string][]> = {
  DRAFT: [["PUBLISHED", "Publish"], ["CANCELLED", "Cancel examination"]],
  PUBLISHED: [["DRAFT", "Return to draft"], ["COMPLETED", "Mark completed"], ["CANCELLED", "Cancel examination"]],
};

async function load<T>(url: string): Promise<T> {
  const response = await fetch(url, { cache: "no-store" });
  if (!response.ok) throw new Error("Unable to load examination information.");
  return response.json();
}

export default function AdminExaminationResults() {
  const [exams, setExams] = useState<Examination[]>([]);
  const [students, setStudents] = useState<Student[]>([]);
  const [results, setResults] = useState<Result[]>([]);
  const [examId, setExamId] = useState("");
  const [form, setForm] = useState(emptyExam);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [studentEmail, setStudentEmail] = useState("");
  const [marks, setMarks] = useState("");
  const [grade, setGrade] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const exam = exams.find((item) => item.id === examId);

  const loadExams = useCallback(async () => {
    const loaded = await load<Examination[]>("/api/admin/examinations");
    setExams(loaded);
    setExamId((current) => current || loaded[0]?.id || "");
  }, []);

  useEffect(() => {
    Promise.all([loadExams(), load<Student[]>("/api/admin/students?status=ACTIVE").then(setStudents)])
      .catch((error) => setMessage(messageOf(error)))
      .finally(() => setLoading(false));
  }, [loadExams]);

  useEffect(() => {
    let current = true;
    setResults([]);
    if (examId) load<Result[]>(`/api/admin/examinations/${examId}/results`)
      .then((loaded) => { if (current) setResults(loaded); })
      .catch((error) => { if (current) setMessage(messageOf(error)); });
    return () => { current = false; };
  }, [examId]);

  async function run(action: () => Promise<string>) {
    setBusy(true); setMessage("");
    try { setMessage(await action()); } catch (error) { setMessage(messageOf(error)); } finally { setBusy(false); }
  }

  function saveExam(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      const saved = await send<Examination>(editingId ? `/api/admin/examinations/${editingId}` : "/api/admin/examinations", editingId ? "PUT" : "POST", {
        ...form,
        description: exams.find((item) => item.id === editingId)?.description ?? null,
        startsAt: new Date(form.startsAt).toISOString(),
        endsAt: new Date(form.endsAt).toISOString(),
        capacity: Number(form.capacity),
        maxMarks: Number(form.maxMarks),
      });
      setForm(emptyExam); setEditingId(null);
      await loadExams(); setExamId(saved.id);
      return editingId ? "Examination updated." : "Examination created as a draft.";
    });
  }

  function edit(item: Examination) {
    setEditingId(item.id);
    setForm({ title: item.title, venue: item.venue, startsAt: toLocalInput(item.startsAt), endsAt: toLocalInput(item.endsAt), capacity: String(item.capacity), maxMarks: String(item.maxMarks) });
  }

  function changeStatus(status: string, label: string) {
    if (!exam || (status === "CANCELLED" && !window.confirm(`${label} “${exam.title}”? This cannot be undone.`))) return;
    void run(async () => {
      await send(`/api/admin/examinations/${exam.id}/status`, "PUT", { status });
      await loadExams();
      return "Examination status updated.";
    });
  }

  function saveResult(email: string, value: number, valueGrade: string | null, publish: boolean) {
    void run(async () => {
      await send(`/api/admin/examinations/${examId}/results`, "POST", { studentEmail: email, marksObtained: value, grade: valueGrade, publish });
      setResults(await load<Result[]>(`/api/admin/examinations/${examId}/results`));
      setStudentEmail(""); setMarks(""); setGrade("");
      return publish ? "Result published." : "Result saved as a draft.";
    });
  }

  const field = (name: keyof typeof emptyExam, label: string, type = "text") => <label className="text-xs text-gray-600">{label}
    <input required type={type} min={type === "number" ? 1 : undefined} maxLength={name === "title" ? 200 : 255} value={form[name]} onChange={(event) => setForm({ ...form, [name]: event.target.value })} className="mt-1 w-full rounded border border-gray-300 px-3 py-2 text-sm" />
  </label>;

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Term examinations</h2>
    <form onSubmit={saveExam} className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
      {field("title", "Title")}
      {field("startsAt", "Starts", "datetime-local")}
      {field("endsAt", "Ends", "datetime-local")}
      {field("venue", "Venue")}
      {field("capacity", "Capacity", "number")}
      {field("maxMarks", "Maximum marks", "number")}
      <div className="flex gap-2">
        <button disabled={busy} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">{editingId ? "Update examination" : "Create examination"}</button>
        {editingId && <button type="button" className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" onClick={() => { setEditingId(null); setForm(emptyExam); }}>Cancel</button>}
      </div>
    </form>
    {message && <p role="status" className="mt-3 text-sm text-gray-700">{message}</p>}
    <div className="mt-6 border-t border-gray-100 pt-5">
      {loading ? <p className="text-sm text-gray-500">Loading examinations…</p> : exams.length === 0 ? <p className="text-sm text-gray-500">No examinations yet.</p> : <>
        <label htmlFor="exam-select" className="mb-2 block text-sm font-medium text-gray-700">Manage an examination</label>
        <select id="exam-select" value={examId} onChange={(event) => setExamId(event.target.value)} className="w-full rounded border border-gray-300 px-3 py-2 text-sm sm:max-w-md">
          {exams.map((item) => <option key={item.id} value={item.id}>{item.title} · {item.status}</option>)}
        </select>
        {exam && <div className="mt-3 flex flex-wrap gap-2">
          {transitions[exam.status] && <button type="button" disabled={busy} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" onClick={() => edit(exam)}>Edit</button>}
          {transitions[exam.status]?.map(([status, label]) => <button key={status} type="button" disabled={busy} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" onClick={() => changeStatus(status, label)}>{label}</button>)}
        </div>}
        {exam && exam.status !== "CANCELLED" && <form onSubmit={(event) => { event.preventDefault(); saveResult(studentEmail, Number(marks), grade, true); }} className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <select required aria-label="Student" value={studentEmail} onChange={(event) => setStudentEmail(event.target.value)} className="w-full rounded border border-gray-300 px-3 py-2 text-sm">
            <option value="">Select a student</option>
            {students.map((student) => <option key={student.id} value={student.email}>{student.firstName} {student.lastName} ({student.email})</option>)}
          </select>
          <input required type="number" min={0} max={exam.maxMarks} step="0.01" aria-label="Marks" placeholder={`Marks (max ${exam.maxMarks})`} value={marks} onChange={(event) => setMarks(event.target.value)} className="w-full rounded border border-gray-300 px-3 py-2 text-sm" />
          <input maxLength={20} aria-label="Grade" placeholder="Grade" value={grade} onChange={(event) => setGrade(event.target.value)} className="w-full rounded border border-gray-300 px-3 py-2 text-sm" />
          <button disabled={busy} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">Save and publish</button>
        </form>}
        <div className="mt-4 divide-y divide-gray-100">
          {results.map((result) => <div key={result.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
            <span className="break-all">{result.studentEmail} — {result.marksObtained}/{result.maxMarks} · {result.grade ?? "—"} <span className="text-xs text-gray-500">{result.status}</span></span>
            {result.status === "PUBLISHED" && <button type="button" disabled={busy} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" onClick={() => saveResult(result.studentEmail, result.marksObtained, result.grade, false)}>Unpublish</button>}
          </div>)}
          {results.length === 0 && <p className="py-3 text-sm text-gray-500">No results have been entered for this examination.</p>}
        </div>
      </>}
    </div>
  </section>;
}
