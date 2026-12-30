"use client";

import { FormEvent, useState } from "react";
import AdminAssessmentMarks from "@/components/AdminAssessmentMarks";
import { send } from "@/lib/client/api";
import { inputClass, labelClass, LoadState, Notice, primaryButton, secondaryButton, useAction, useLoad } from "@/components/ui";

type Subject = { id: string; code: string; name: string; description?: string | null; active: boolean };
type Assessment = {
  id: string; subjectCode: string; subjectName: string; title: string;
  year: number; month: number; assessmentNumber: number; maxMarks: number;
};

export default function AdminAssessments() {
  const subjects = useLoad<Subject[]>("/api/admin/subjects");
  const assessments = useLoad<Assessment[]>("/api/admin/assessments");
  const { busy, feedback, run } = useAction();
  const [subjectId, setSubjectId] = useState("");
  const [title, setTitle] = useState("");
  const [year, setYear] = useState(String(new Date().getFullYear()));
  const [month, setMonth] = useState(String(new Date().getMonth() + 1));
  const [number, setNumber] = useState("1");
  const [maxMarks, setMaxMarks] = useState("100");
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [subjectCode, setSubjectCode] = useState("");
  const [subjectName, setSubjectName] = useState("");
  const [editing, setEditing] = useState<Subject | null>(null);
  const activeSubjects = subjects.data?.filter((subject) => subject.active) ?? [];
  const chosenSubject = activeSubjects.some((subject) => subject.id === subjectId) ? subjectId : activeSubjects[0]?.id ?? "";

  function clearSubjectForm() { setEditing(null); setSubjectCode(""); setSubjectName(""); }

  function saveSubject(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      await send(editing ? `/api/admin/subjects/${editing.id}` : "/api/admin/subjects", editing ? "PUT" : "POST",
        { code: subjectCode, name: subjectName, description: editing?.description ?? null });
      const text = editing ? "Subject updated." : "Subject created.";
      clearSubjectForm();
      subjects.reload();
      return text;
    });
  }

  function toggleSubject(subject: Subject) {
    void run(async () => {
      await send(`/api/admin/subjects/${subject.id}`, "PATCH", { active: !subject.active });
      subjects.reload();
      return subject.active ? "Subject deactivated." : "Subject activated.";
    });
  }

  function createAssessment(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      await send("/api/admin/assessments", "POST", { subjectId: chosenSubject, title, year: Number(year), month: Number(month), assessmentNumber: Number(number), maxMarks: Number(maxMarks) });
      setTitle("");
      assessments.reload();
      return "Assessment created.";
    });
  }

  return <section className="mt-6 rounded-xl border border-gray-200 bg-white p-4 sm:p-6">
    <h2 className="text-lg font-semibold text-navy-900">Subjects and monthly assessments</h2>
    <Notice feedback={feedback} />
    <h3 className="mt-4 font-medium text-navy-900">Subjects</h3>
    <form onSubmit={saveSubject} className="mt-2 grid gap-3 sm:grid-cols-[10rem_1fr_auto] sm:items-end">
      <label className={labelClass}>Subject code<input required maxLength={20} value={subjectCode} onChange={(event) => setSubjectCode(event.target.value)} className={inputClass} /></label>
      <label className={labelClass}>Subject name<input required maxLength={150} value={subjectName} onChange={(event) => setSubjectName(event.target.value)} className={inputClass} /></label>
      <div className="flex gap-2">
        <button disabled={busy} className={primaryButton}>{editing ? "Save subject" : "Add subject"}</button>
        {editing && <button type="button" onClick={clearSubjectForm} className={secondaryButton}>Cancel</button>}
      </div>
    </form>
    <LoadState loading={subjects.loading} error={subjects.error} onRetry={subjects.reload} what="subjects" />
    <ul className="mt-2 divide-y divide-gray-100 border-b border-gray-100">
      {subjects.data?.map((subject) => <li key={subject.id} className="flex flex-wrap items-center justify-between gap-2 py-3 text-sm">
        <span className="text-gray-700"><strong className="text-navy-800">{subject.code}</strong> — {subject.name} <span className="text-xs text-gray-600">· {subject.active ? "Active" : "Inactive"}</span></span>
        <span className="flex gap-2">
          <button type="button" disabled={busy} aria-label={`Edit ${subject.code}`} onClick={() => { setEditing(subject); setSubjectCode(subject.code); setSubjectName(subject.name); }} className={secondaryButton}>Edit</button>
          <button type="button" disabled={busy} aria-label={`${subject.active ? "Deactivate" : "Activate"} ${subject.code}`} onClick={() => toggleSubject(subject)} className={secondaryButton}>{subject.active ? "Deactivate" : "Activate"}</button>
        </span>
      </li>)}
    </ul>
    {subjects.data?.length === 0 && <p className="py-3 text-sm text-gray-600">No subjects have been created.</p>}

    <h3 className="mt-6 font-medium text-navy-900">New monthly assessment</h3>
    <form onSubmit={createAssessment} className="mt-2 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
      <label className={labelClass}>Subject<select required value={chosenSubject} onChange={(event) => setSubjectId(event.target.value)} className={inputClass}>
        {activeSubjects.map((subject) => <option key={subject.id} value={subject.id}>{subject.code} — {subject.name}</option>)}
      </select></label>
      <label className={labelClass}>Assessment title<input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} className={inputClass} /></label>
      <label className={labelClass}>Year<input required type="number" min={2000} max={2100} value={year} onChange={(event) => setYear(event.target.value)} className={inputClass} /></label>
      <label className={labelClass}>Month (1–12)<input required type="number" min={1} max={12} value={month} onChange={(event) => setMonth(event.target.value)} className={inputClass} /></label>
      <label className={labelClass}>Assessment number<input required type="number" min={1} value={number} onChange={(event) => setNumber(event.target.value)} className={inputClass} /></label>
      <label className={labelClass}>Maximum marks<input required type="number" min={1} value={maxMarks} onChange={(event) => setMaxMarks(event.target.value)} className={inputClass} /></label>
      <div><button disabled={busy || !chosenSubject} className={primaryButton}>Create assessment</button></div>
    </form>

    <h3 className="mt-6 font-medium text-navy-900">Assessments</h3>
    <LoadState loading={assessments.loading} error={assessments.error} onRetry={assessments.reload} what="assessments" />
    <div className="mt-2 divide-y divide-gray-100">
      {assessments.data?.map((assessment) => <div key={assessment.id} className="py-3 text-sm text-gray-700">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <p><strong className="text-navy-800">{assessment.subjectCode}</strong> — {assessment.title} ({assessment.year}-{String(assessment.month).padStart(2, "0")}, #{assessment.assessmentNumber}, max {assessment.maxMarks})</p>
          <button type="button" aria-expanded={selectedId === assessment.id} onClick={() => setSelectedId(selectedId === assessment.id ? null : assessment.id)} className={secondaryButton}>{selectedId === assessment.id ? "Close marks" : "Manage marks"}</button>
        </div>
        {selectedId === assessment.id && <AdminAssessmentMarks assessmentId={assessment.id} maxMarks={assessment.maxMarks} />}
      </div>)}
      {assessments.data?.length === 0 && <p className="py-3 text-sm text-gray-600">No monthly assessments have been created.</p>}
    </div>
  </section>;
}
