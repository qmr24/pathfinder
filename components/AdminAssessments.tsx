"use client";

import { FormEvent, useState } from "react";
import AdminAssessmentMarks from "@/components/AdminAssessmentMarks";
import AudienceFields, { Audience, describeAudience, Target, targetBody } from "@/components/AudienceFields";
import { send } from "@/lib/client/api";
import { Field, inputClass, LoadState, Notice, primaryButton, RequiredNote, secondaryButton, sectionClass, useAction, useLoad } from "@/components/ui";

type Subject = { id: string; code: string; name: string; description?: string | null; active: boolean };
type Assessment = {
  id: string; subjectCode: string; subjectName: string; title: string;
  year: number; month: number; assessmentNumber: number; maxMarks: number;
  assessmentDate: string | null; audience: Audience; batchYear: number | null;
};

const months = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"];
const audienceChoices: Audience[] = ["ALL", "BATCH", "SUBJECT_BATCH", "SUBJECT"];
const subjectAndBatch: Target = { audience: "SUBJECT_BATCH", subjectId: "", batchYear: "" };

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
  const [date, setDate] = useState("");
  const [target, setTarget] = useState<Target>(subjectAndBatch);
  const [editingAssessment, setEditingAssessment] = useState<string | null>(null);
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
      await send("/api/admin/assessments", "POST", { subjectId: chosenSubject, title, year: Number(year), month: Number(month), assessmentNumber: Number(number), maxMarks: Number(maxMarks), assessmentDate: date || null,
        audience: target.audience, batchYear: targetBody(target).batchYear });
      setTitle("");
      setDate("");
      assessments.reload();
      return "Assessment created.";
    });
  }

  function updateAssessment(event: FormEvent<HTMLFormElement>, assessment: Assessment, next: Target) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    void run(async () => {
      await send(`/api/admin/assessments/${assessment.id}`, "PUT", { title: data.get("title"), maxMarks: Number(data.get("maxMarks")),
        assessmentDate: data.get("date") || null, audience: next.audience, batchYear: targetBody(next).batchYear });
      setEditingAssessment(null);
      setSelectedId(null);
      assessments.reload();
      return "Assessment saved.";
    });
  }

  return <section className={sectionClass}>
    <h2 className="text-xl font-semibold text-navy-900">Subjects and monthly assessments</h2>
    <p className="mt-2 text-sm text-gray-600">Monthly assessments are created here. Term tests, which students book a seat for, are under <a href="#examinations" className="font-medium text-navy-800 underline">Examinations</a>.</p>
    <RequiredNote />
    <Notice feedback={feedback} />
    <h3 className="mt-4 text-lg font-medium text-navy-900">Subjects</h3>
    <form onSubmit={saveSubject} className="mt-2 grid items-start gap-4 sm:grid-cols-2">
      <Field label="Subject code" hint="A short unique code, for example ACC."><input required maxLength={20} value={subjectCode} onChange={(event) => setSubjectCode(event.target.value)} placeholder="ACC" className={inputClass} /></Field>
      <Field label="Subject name" hint="The full name students see."><input required maxLength={150} value={subjectName} onChange={(event) => setSubjectName(event.target.value)} placeholder="Accounting" className={inputClass} /></Field>
      <div className="flex gap-2 sm:col-span-2">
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

    <h3 className="mt-6 text-lg font-medium text-navy-900">New monthly assessment</h3>
    <form onSubmit={createAssessment} className="mt-2 grid items-start gap-4 sm:grid-cols-2">
      <Field label="Subject" hint={activeSubjects.length === 0 ? "Add a subject above first." : undefined}><select required value={chosenSubject} onChange={(event) => setSubjectId(event.target.value)} className={inputClass}>
        {activeSubjects.map((subject) => <option key={subject.id} value={subject.id}>{subject.code} — {subject.name}</option>)}
      </select></Field>
      <Field label="Assessment title"><input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="June monthly test" className={inputClass} /></Field>
      <AudienceFields fixedSubject options={audienceChoices} value={target} onChange={setTarget} />
      <Field label="Year" hint="The calendar year the assessment belongs to."><input required type="number" min={2000} max={2100} value={year} onChange={(event) => setYear(event.target.value)} className={inputClass} /></Field>
      <Field label="Month" hint="The month the assessment belongs to."><select required value={month} onChange={(event) => setMonth(event.target.value)} className={inputClass}>
        {months.map((name, index) => <option key={name} value={index + 1}>{name}</option>)}
      </select></Field>
      <Field label="Assessment number" hint="1 for the first assessment of this subject in that month, 2 for the second."><input required type="number" min={1} max={100} value={number} onChange={(event) => setNumber(event.target.value)} className={inputClass} /></Field>
      <Field label="Maximum marks" hint="The total marks a student can score, for example 100."><input required type="number" min={1} value={maxMarks} onChange={(event) => setMaxMarks(event.target.value)} className={inputClass} /></Field>
      <Field label="Assessment date" hint="Without a date it stays on students’ dashboards until the month ends."><input type="date" value={date} onChange={(event) => setDate(event.target.value)} className={inputClass} /></Field>
      <div className="sm:col-span-2"><button disabled={busy || !chosenSubject} className={primaryButton}>Create assessment</button></div>
    </form>

    <h3 className="mt-6 text-lg font-medium text-navy-900">Assessments</h3>
    <LoadState loading={assessments.loading} error={assessments.error} onRetry={assessments.reload} what="assessments" />
    <div className="mt-2 divide-y divide-gray-100">
      {assessments.data?.map((assessment) => <div key={assessment.id} className="py-3 text-sm text-gray-700">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <p className="min-w-0 break-words"><strong className="text-navy-800">{assessment.subjectCode}</strong> — {assessment.title}
            <span className="block text-gray-600">{months[assessment.month - 1]} {assessment.year}, number {assessment.assessmentNumber} · out of {assessment.maxMarks} marks · For: {describeAudience(assessment)}</span></p>
          <span className="flex gap-2">
            <button type="button" aria-expanded={editingAssessment === assessment.id} aria-label={`Edit ${assessment.title}`} onClick={() => setEditingAssessment(editingAssessment === assessment.id ? null : assessment.id)} className={secondaryButton}>{editingAssessment === assessment.id ? "Cancel edit" : "Edit"}</button>
            <button type="button" aria-expanded={selectedId === assessment.id} onClick={() => setSelectedId(selectedId === assessment.id ? null : assessment.id)} className={secondaryButton}>{selectedId === assessment.id ? "Close marks" : "Manage marks"}</button>
          </span>
        </div>
        {editingAssessment === assessment.id && <AssessmentEditor assessment={assessment} busy={busy} onSave={updateAssessment} />}
        {selectedId === assessment.id && <AdminAssessmentMarks assessmentId={assessment.id} maxMarks={assessment.maxMarks} />}
      </div>)}
      {assessments.data?.length === 0 && <p className="py-3 text-sm text-gray-600">No monthly assessments have been created.</p>}
    </div>
  </section>;
}

function AssessmentEditor({ assessment, busy, onSave }: { assessment: Assessment; busy: boolean; onSave: (event: FormEvent<HTMLFormElement>, assessment: Assessment, target: Target) => void }) {
  const [target, setTarget] = useState<Target>({ audience: assessment.audience, subjectId: "", batchYear: assessment.batchYear ? String(assessment.batchYear) : "" });
  return <form aria-label={`Edit ${assessment.title}`} onSubmit={(event) => onSave(event, assessment, target)} className="mt-3 grid items-start gap-4 rounded-lg bg-gray-50 p-3 sm:grid-cols-2">
    <Field label="Assessment title"><input name="title" required maxLength={200} defaultValue={assessment.title} className={inputClass} /></Field>
    <Field label="Maximum marks" hint="Cannot be lower than a mark already entered."><input name="maxMarks" required type="number" min={1} defaultValue={assessment.maxMarks} className={inputClass} /></Field>
    <Field label="Assessment date"><input name="date" type="date" defaultValue={assessment.assessmentDate ?? ""} className={inputClass} /></Field>
    <AudienceFields fixedSubject options={audienceChoices} value={target} onChange={setTarget} />
    <div className="sm:col-span-2"><button disabled={busy} className={primaryButton}>Save assessment</button></div>
  </form>;
}
