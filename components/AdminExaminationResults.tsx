"use client";

import { FormEvent, useCallback, useEffect, useState } from "react";
import { messageOf, send, toLocalInput } from "@/lib/client/api";
import AdminExamBookings from "@/components/AdminExamBookings";
import AudienceFields, { Audience, describeAudience, Subject, Target, targetBody } from "@/components/AudienceFields";
import { dangerButton, Feedback, Field, inputClass, Notice, primaryButton, RequiredNote, secondaryButton, sectionClass } from "@/components/ui";

type Examination = { id: string; title: string; description: string | null; startsAt: string; endsAt: string; venue: string; capacity: number; maxMarks: number; status: string; bookingOpensAt: string | null; bookingClosesAt: string | null; audience: Audience; subjectId: string | null; subjectName: string | null; batchYear: number | null };
type Result = { id: string; studentEmail: string; marksObtained: number; maxMarks: number; grade: string | null; status: string };
type Student = { email: string; firstName: string; lastName: string };

const emptyExam = { title: "", description: "", date: "", startTime: "", endTime: "", venue: "", capacity: "100", maxMarks: "100", bookingOpensAt: "", bookingClosesAt: "" };
const everyone: Target = { audience: "ALL", subjectId: "", batchYear: "" };

function duration(start: string, end: string) {
  const [startHour, startMinute] = start.split(":").map(Number);
  const [endHour, endMinute] = end.split(":").map(Number);
  const minutes = endHour * 60 + endMinute - startHour * 60 - startMinute;
  return minutes > 0 ? `Lasts ${Math.floor(minutes / 60)} h ${minutes % 60} min.` : "Must be later than the start time.";
}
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
  const [target, setTarget] = useState<Target>(everyone);
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [studentEmail, setStudentEmail] = useState("");
  const [marks, setMarks] = useState("");
  const [grade, setGrade] = useState("");
  const [message, setMessage] = useState<Feedback>(null);
  const fail = (error: unknown) => setMessage({ text: messageOf(error), failed: true });
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const exam = exams.find((item) => item.id === examId);

  const loadExams = useCallback(async () => {
    const loaded = await load<Examination[]>("/api/admin/examinations");
    setExams(loaded);
    setExamId((current) => current || loaded[0]?.id || "");
  }, []);

  useEffect(() => {
    Promise.all([loadExams(), load<Subject[]>("/api/admin/subjects").then(setSubjects)])
      .catch(fail)
      .finally(() => setLoading(false));
  }, [loadExams]);

  useEffect(() => {
    let current = true;
    setResults([]);
    setStudentEmail(""); setMarks(""); setGrade("");
    setStudents([]);
    if (examId) load<Student[]>(`/api/admin/examinations/${examId}/eligible-students`)
      .then((loaded) => { if (current) setStudents(loaded); })
      .catch((error) => { if (current) fail(error); });
    if (examId) load<Result[]>(`/api/admin/examinations/${examId}/results`)
      .then((loaded) => { if (current) setResults(loaded); })
      .catch((error) => { if (current) fail(error); });
    return () => { current = false; };
    // The eligible students change when the audience of the selected examination does.
  }, [examId, exam?.audience, exam?.batchYear, exam?.subjectId]);

  async function run(action: () => Promise<string>) {
    setBusy(true); setMessage(null);
    try { setMessage({ text: await action(), failed: false }); } catch (error) { fail(error); } finally { setBusy(false); }
  }

  function clear() { setEditingId(null); setForm(emptyExam); setTarget(everyone); }

  function saveExam(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      const { date, startTime, endTime, ...rest } = form;
      // The form edits one day. An examination already stored across several days keeps its length.
      const original = exams.find((item) => item.id === editingId);
      const day = (iso: string) => new Date(`${toLocalInput(iso).slice(0, 10)}T00:00`).getTime();
      const extraDays = original ? Math.round((day(original.endsAt) - day(original.startsAt)) / 86_400_000) : 0;
      const ends = new Date(`${date}T${endTime}`);
      ends.setDate(ends.getDate() + extraDays);
      const saved = await send<Examination>(editingId ? `/api/admin/examinations/${editingId}` : "/api/admin/examinations", editingId ? "PUT" : "POST", {
        ...rest,
        ...targetBody(target),
        description: form.description.trim() || null,
        startsAt: new Date(`${date}T${startTime}`).toISOString(),
        endsAt: ends.toISOString(),
        capacity: Number(form.capacity),
        maxMarks: Number(form.maxMarks),
        bookingOpensAt: form.bookingOpensAt ? new Date(form.bookingOpensAt).toISOString() : null,
        bookingClosesAt: form.bookingClosesAt ? new Date(form.bookingClosesAt).toISOString() : null,
      });
      clear();
      await loadExams(); setExamId(saved.id);
      return editingId ? "Examination updated." : "Examination created as a draft. Publish it below so students can see it.";
    });
  }

  function edit(item: Examination) {
    setEditingId(item.id);
    const starts = toLocalInput(item.startsAt);
    setForm({ title: item.title, description: item.description ?? "", venue: item.venue, date: starts.slice(0, 10), startTime: starts.slice(11, 16), endTime: toLocalInput(item.endsAt).slice(11, 16), capacity: String(item.capacity), maxMarks: String(item.maxMarks), bookingOpensAt: toLocalInput(item.bookingOpensAt), bookingClosesAt: toLocalInput(item.bookingClosesAt) });
    setTarget({ audience: item.audience, subjectId: item.subjectId ?? "", batchYear: item.batchYear ? String(item.batchYear) : "" });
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
    if (publish && !window.confirm(`Publish ${value} marks for ${email} in “${exam?.title}”? The student will be able to see it.`)) return;
    void run(async () => {
      await send(`/api/admin/examinations/${examId}/results`, "POST", { studentEmail: email, marksObtained: value, grade: valueGrade, publish });
      setResults(await load<Result[]>(`/api/admin/examinations/${examId}/results`));
      setStudentEmail(""); setMarks(""); setGrade("");
      return publish ? "Result published." : "Result saved as a draft.";
    });
  }

  const set = (name: keyof typeof emptyExam) => (event: { target: { value: string } }) => setForm({ ...form, [name]: event.target.value });

  return <section className={sectionClass}>
    <h2 className="text-xl font-semibold text-navy-900">Term tests and examinations</h2>
    <p className="mt-2 text-sm text-gray-600">Create the examination, then publish it. Students in the chosen audience can then enrol for a seat.</p>
    <RequiredNote />
    <form onSubmit={saveExam} className="mt-4 grid items-start gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <Field label="Examination title" className="sm:col-span-2 lg:col-span-3"><input required maxLength={200} value={form.title} onChange={set("title")} placeholder="Accounting term test 1" className={inputClass} /></Field>
      <Field label="Description" className="sm:col-span-2 lg:col-span-3" hint="Syllabus covered and what to bring. Students see this."><textarea rows={3} maxLength={5000} value={form.description} onChange={set("description")} className={inputClass} /></Field>
      <AudienceFields value={target} onChange={setTarget} subjects={subjects} />
      <Field label="Examination date"><input required type="date" value={form.date} onChange={set("date")} className={inputClass} /></Field>
      <Field label="Start time"><input required type="time" value={form.startTime} onChange={set("startTime")} className={inputClass} /></Field>
      <Field label="End time" hint={form.startTime && form.endTime ? duration(form.startTime, form.endTime) : undefined}><input required type="time" value={form.endTime} onChange={set("endTime")} className={inputClass} /></Field>
      <Field label="Venue"><input required maxLength={255} value={form.venue} onChange={set("venue")} placeholder="Main hall" className={inputClass} /></Field>
      <Field label="Capacity (students)" hint="The most students who can enrol."><input required type="number" min={1} value={form.capacity} onChange={set("capacity")} className={inputClass} /></Field>
      <Field label="Maximum marks" hint="The total marks a student can score, for example 100."><input required type="number" min={1} value={form.maxMarks} onChange={set("maxMarks")} className={inputClass} /></Field>
      <Field label="Enrolment opens" hint="Leave empty to open as soon as it is published."><input type="datetime-local" value={form.bookingOpensAt} onChange={set("bookingOpensAt")} className={inputClass} /></Field>
      <Field label="Enrolment deadline" hint="Leave empty to accept enrolments until it starts."><input type="datetime-local" value={form.bookingClosesAt} onChange={set("bookingClosesAt")} className={inputClass} /></Field>
      <div className="flex gap-2 sm:col-span-2 lg:col-span-3">
        <button disabled={busy} className={primaryButton}>{editingId ? "Update examination" : "Create examination"}</button>
        {editingId && <button type="button" className={secondaryButton} onClick={clear}>Cancel edit</button>}
      </div>
    </form>
    <Notice feedback={message} />
    <div className="mt-6 border-t border-gray-100 pt-5">
      {loading ? <p className="text-sm text-gray-600">Loading examinations…</p> : exams.length === 0 ? <p className="text-sm text-gray-600">No examinations yet.</p> : <>
        <label htmlFor="exam-select" className="mb-2 block text-sm font-medium text-gray-700">Manage an examination</label>
        <select id="exam-select" value={examId} onChange={(event) => { setMessage(null); setExamId(event.target.value); }} className={`${inputClass} sm:max-w-xl`}>
          {exams.map((item) => <option key={item.id} value={item.id}>{item.title} · {item.status.toLowerCase()} · {describeAudience(item)}</option>)}
        </select>
        {exam && <p className="mt-2 text-sm text-gray-700">For: {describeAudience(exam)} · {new Date(exam.startsAt).toLocaleString()} · {exam.venue}</p>}
        {exam && <div className="mt-3 flex flex-wrap gap-2">
          {transitions[exam.status] && <button type="button" disabled={busy} className={secondaryButton} onClick={() => edit(exam)}>Edit</button>}
          {transitions[exam.status]?.map(([status, label]) => <button key={status} type="button" disabled={busy} className={status === "CANCELLED" ? dangerButton : secondaryButton} onClick={() => changeStatus(status, label)}>{label}</button>)}
        </div>}
        {exam && exam.status !== "CANCELLED" && <form aria-label="Enter a result" onSubmit={(event) => { event.preventDefault(); const submitter = (event.nativeEvent as SubmitEvent).submitter as HTMLButtonElement; saveResult(studentEmail, Number(marks), grade, submitter.value === "publish"); }} className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4 lg:items-end">
          <Field label="Student" hint={students.length === 0 ? "No active student matches this audience." : undefined}><select required value={studentEmail} onChange={(event) => setStudentEmail(event.target.value)} className={inputClass}>
            <option value="">Select a student</option>
            {students.map((student) => <option key={student.email} value={student.email}>{student.firstName} {student.lastName} ({student.email})</option>)}
          </select></Field>
          <Field label={`Marks (maximum ${exam.maxMarks})`}><input required type="number" min={0} max={exam.maxMarks} step="0.01" value={marks} onChange={(event) => setMarks(event.target.value)} className={inputClass} /></Field>
          <Field label="Grade"><input maxLength={20} value={grade} onChange={(event) => setGrade(event.target.value)} placeholder="A" className={inputClass} /></Field>
          <div className="flex flex-wrap gap-2">
            <button disabled={busy} value="draft" className={secondaryButton}>Save draft</button>
            <button disabled={busy} value="publish" className={primaryButton}>Save and publish</button>
          </div>
        </form>}
        <ul className="mt-4 divide-y divide-gray-100">
          {results.map((result) => <li key={result.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
            <span className="min-w-0 break-all">{result.studentEmail} — {result.marksObtained}/{result.maxMarks} · {result.grade ?? "—"} <span className="text-xs text-gray-600">{result.status === "PUBLISHED" ? "Published" : "Draft"}</span></span>
            {result.status === "PUBLISHED"
              ? <button type="button" disabled={busy} aria-label={`Unpublish result for ${result.studentEmail}`} className={secondaryButton} onClick={() => saveResult(result.studentEmail, result.marksObtained, result.grade, false)}>Unpublish</button>
              : exam?.status !== "CANCELLED" && <button type="button" disabled={busy} aria-label={`Publish result for ${result.studentEmail}`} className={secondaryButton} onClick={() => saveResult(result.studentEmail, result.marksObtained, result.grade, true)}>Publish</button>}
          </li>)}
        </ul>
        {results.length === 0 && <p className="py-3 text-sm text-gray-600">No results have been entered for this examination.</p>}
        {exam && <AdminExamBookings key={exam.id} examinationId={exam.id} title={exam.title} startsAt={exam.startsAt} cancelled={exam.status === "CANCELLED"} />}
      </>}
    </div>
  </section>;
}
