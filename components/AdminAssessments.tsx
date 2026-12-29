"use client";

import { useEffect, useState } from "react";
import AdminAssessmentMarks from "@/components/AdminAssessmentMarks";

type Subject = { id: string; code: string; name: string; description?: string | null; active: boolean };
type Assessment = {
  id: string; subjectCode: string; subjectName: string; title: string;
  year: number; month: number; assessmentNumber: number; maxMarks: number;
};

export default function AdminAssessments() {
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [assessments, setAssessments] = useState<Assessment[]>([]);
  const [subjectId, setSubjectId] = useState("");
  const [title, setTitle] = useState("");
  const [year, setYear] = useState(String(new Date().getFullYear()));
  const [month, setMonth] = useState(String(new Date().getMonth() + 1));
  const [number, setNumber] = useState("1");
  const [maxMarks, setMaxMarks] = useState("100");
  const [message, setMessage] = useState("");
  const [saving, setSaving] = useState(false);
  const [selectedAssessmentId, setSelectedAssessmentId] = useState<string | null>(null);
  const [subjectCode, setSubjectCode] = useState("");
  const [subjectName, setSubjectName] = useState("");
  const [editingSubjectId, setEditingSubjectId] = useState<string | null>(null);

  async function load() {
    const [subjectResponse, assessmentResponse] = await Promise.all([
      fetch("/api/admin/subjects", { cache: "no-store" }),
      fetch("/api/admin/assessments", { cache: "no-store" }),
    ]);
    if (!subjectResponse.ok || !assessmentResponse.ok) throw new Error();
    const loadedSubjects = (await subjectResponse.json()) as Subject[];
    setSubjects(loadedSubjects);
    if (!subjectId && loadedSubjects.length) setSubjectId(loadedSubjects[0].id);
    setAssessments(await assessmentResponse.json());
  }

  useEffect(() => { void load().catch(() => setMessage("Unable to load academic data.")); }, []);

  async function createAssessment(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch("/api/admin/assessments", {
        method: "POST",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ subjectId, title, year: Number(year), month: Number(month), assessmentNumber: Number(number), maxMarks: Number(maxMarks) }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to create assessment.");
      setTitle("");
      setMessage("Assessment created.");
      await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to create assessment.");
    } finally {
      setSaving(false);
    }
  }

  async function createSubject(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSaving(true);
    setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(editingSubjectId ? `/api/admin/subjects/${editingSubjectId}` : "/api/admin/subjects", {
        method: editingSubjectId ? "PUT" : "POST",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ code: subjectCode, name: subjectName, description: null }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to create subject.");
      setSubjectCode(""); setSubjectName(""); setEditingSubjectId(null); setMessage(editingSubjectId ? "Subject updated." : "Subject created."); await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to create subject.");
    } finally { setSaving(false); }
  }

  async function toggleSubject(subject: Subject) {
    setSaving(true);
    setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(`/api/admin/subjects/${subject.id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ active: !subject.active }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to update subject status.");
      setMessage(subject.active ? "Subject deactivated." : "Subject activated.");
      await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to update subject status.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
      <h2 className="text-lg font-semibold text-navy-900">Subjects and monthly assessments</h2>
      <form onSubmit={createSubject} className="mt-4 flex flex-wrap gap-3 border-b border-gray-100 pb-4">
        <input required maxLength={20} value={subjectCode} onChange={(event) => setSubjectCode(event.target.value)} placeholder="Subject code" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <input required maxLength={150} value={subjectName} onChange={(event) => setSubjectName(event.target.value)} placeholder="Subject name" className="min-w-52 flex-1 rounded border border-gray-300 px-3 py-2 text-sm" />
        <button disabled={saving} className="rounded border border-gray-300 px-4 py-2 text-sm font-medium text-navy-800 disabled:opacity-50">{editingSubjectId ? "Save subject" : "Add subject"}</button>
        {editingSubjectId && <button type="button" onClick={() => { setEditingSubjectId(null); setSubjectCode(""); setSubjectName(""); }} className="rounded border border-gray-300 px-4 py-2 text-sm text-gray-700">Cancel</button>}
      </form>
      <div className="divide-y divide-gray-100 border-b border-gray-100">
        {subjects.map((subject) => <div key={subject.id} className="flex flex-wrap items-center justify-between gap-2 py-3 text-sm">
          <span className="text-gray-700"><strong className="text-navy-800">{subject.code}</strong> — {subject.name} <span className="text-xs text-gray-500">· {subject.active ? "Active" : "Inactive"}</span></span>
          <div className="flex gap-2">
            <button type="button" disabled={saving} onClick={() => { setEditingSubjectId(subject.id); setSubjectCode(subject.code); setSubjectName(subject.name); }} className="rounded border border-gray-300 px-3 py-1.5 text-xs text-navy-800">Edit</button>
            <button type="button" disabled={saving} onClick={() => void toggleSubject(subject)} className="rounded border border-gray-300 px-3 py-1.5 text-xs text-navy-800">{subject.active ? "Deactivate" : "Activate"}</button>
          </div>
        </div>)}
        {subjects.length === 0 && <p className="py-3 text-sm text-gray-500">No subjects have been created.</p>}
      </div>
      <form onSubmit={createAssessment} className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
        <select required value={subjectId} onChange={(event) => setSubjectId(event.target.value)} className="rounded border border-gray-300 px-3 py-2 text-sm">
          {subjects.map((subject) => <option key={subject.id} value={subject.id}>{subject.code} — {subject.name}</option>)}
        </select>
        <input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="Assessment title" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <input required type="number" min={2000} max={2100} value={year} onChange={(event) => setYear(event.target.value)} aria-label="Year" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <input required type="number" min={1} max={12} value={month} onChange={(event) => setMonth(event.target.value)} aria-label="Month" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <input required type="number" min={1} value={number} onChange={(event) => setNumber(event.target.value)} aria-label="Assessment number" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <input required type="number" min={1} value={maxMarks} onChange={(event) => setMaxMarks(event.target.value)} aria-label="Maximum marks" className="rounded border border-gray-300 px-3 py-2 text-sm" />
        <button disabled={saving || subjects.length === 0} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">{saving ? "Saving…" : "Create assessment"}</button>
      </form>
      {message && <p role="status" className="mt-3 text-sm text-gray-600">{message}</p>}
      <div className="mt-6 divide-y divide-gray-100">
        {assessments.map((assessment) => <div key={assessment.id} className="py-3 text-sm text-gray-700">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <p><strong className="text-navy-800">{assessment.subjectCode}</strong> — {assessment.title} ({assessment.year}-{String(assessment.month).padStart(2, "0")}, #{assessment.assessmentNumber}, max {assessment.maxMarks})</p>
            <button type="button" onClick={() => setSelectedAssessmentId(selectedAssessmentId === assessment.id ? null : assessment.id)} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800">{selectedAssessmentId === assessment.id ? "Close marks" : "Manage marks"}</button>
          </div>
          {selectedAssessmentId === assessment.id && <AdminAssessmentMarks assessmentId={assessment.id} maxMarks={assessment.maxMarks} />}
        </div>)}
        {assessments.length === 0 && <p className="py-3 text-sm text-gray-500">No monthly assessments have been created.</p>}
      </div>
    </section>
  );
}
