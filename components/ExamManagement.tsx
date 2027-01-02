"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { send } from "@/lib/client/api";
import { downloadCsv } from "@/lib/client/csv";
import { Examination, ExamStatus, moment } from "@/lib/client/exams";
import { describeAudience, Subject } from "@/components/AudienceFields";
import ExamForm from "@/components/ExamForm";
import { Badge, dangerButton, Feedback, Field, inputClass, LoadState, matches, Notice, primaryButton, SearchBox, secondaryButton, sectionClass, StatCard, useAction, useLoad } from "@/components/ui";

type Booking = { id: string; studentEmail: string; studentName: string; status: string; bookedAt: string; nic: string | null; school: string | null; alExamYear: number | null };
type Result = { id: string; studentEmail: string; marksObtained: number; maxMarks: number; grade: string | null; status: string };
type Eligible = { email: string; firstName: string; lastName: string };
/** One student in this examination: someone who enrolled, or who has marks without a seat. */
type Row = { email: string; name: string; booking: Booking | null; result: Result | null };

const bookingNames: Record<string, string> = { BOOKED: "Enrolled", ATTENDED: "Attended", ABSENT: "Absent", CANCELLED: "Cancelled" };
const seated = (row: Row) => row.booking !== null && row.booking.status !== "CANCELLED";

export default function ExamManagement({ examinationId }: { examinationId: string }) {
  const base = `/api/admin/examinations/${examinationId}`;
  const exams = useLoad<Examination[]>("/api/admin/examinations");
  const subjects = useLoad<Subject[]>("/api/admin/subjects");
  const bookings = useLoad<Booking[]>(`${base}/bookings`);
  const results = useLoad<Result[]>(`${base}/results`);
  const eligible = useLoad<Eligible[]>(`${base}/eligible-students`);
  const { busy, feedback, run } = useAction();
  const [editing, setEditing] = useState(false);
  const [saved, setSaved] = useState<Feedback>(null);
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState("");
  const exam = exams.data?.find((item) => item.id === examinationId);

  const back = <Link href="/admin/dashboard#examinations" className="text-sm font-medium text-navy-800 underline">← All examinations</Link>;
  if (!exam) return <>{back}
    <LoadState loading={exams.loading} error={exams.error} onRetry={exams.reload} what="the examination" />
    {exams.data && <p className="mt-4 text-sm text-slate-700">This examination does not exist.</p>}
  </>;

  const byEmail = new Map((results.data ?? []).map((result) => [result.studentEmail, result]));
  const rows: Row[] = (bookings.data ?? []).map((booking) => ({ email: booking.studentEmail, name: booking.studentName, booking, result: byEmail.get(booking.studentEmail) ?? null }));
  const listed = new Set(rows.map((row) => row.email));
  for (const result of results.data ?? []) {
    if (listed.has(result.studentEmail)) continue;
    const student = eligible.data?.find((item) => item.email === result.studentEmail);
    rows.push({ email: result.studentEmail, name: student ? `${student.firstName} ${student.lastName}` : result.studentEmail, booking: null, result });
  }

  const enrolled = rows.filter(seated);
  const pending = enrolled.filter((row) => !row.result).length;
  const published = rows.filter((row) => row.result?.status === "PUBLISHED").length;
  const scores = rows.flatMap((row) => (row.result ? [Number(row.result.marksObtained)] : []));
  const cancelled = exam.status === "CANCELLED";
  const started = new Date(exam.startsAt) <= new Date();
  const loaded = bookings.data !== null && results.data !== null;
  const shown = rows.filter((row) => matches(query, row.name, row.email, row.booking?.nic, row.booking?.school)
    && (filter === "" || (filter === "pending" && seated(row) && !row.result) || (filter === "entered" && row.result !== null) || (filter === "cancelled" && row.booking?.status === "CANCELLED")));
  const others = eligible.data?.filter((student) => !rows.some((row) => row.email === student.email && (seated(row) || row.result))) ?? [];

  const reload = () => { bookings.reload(); results.reload(); eligible.reload(); };

  function changeStatus(status: string, question?: string) {
    if (question && !window.confirm(question)) return;
    void run(async () => {
      await send(`${base}/status`, "PUT", { status });
      exams.reload();
      bookings.reload();
      return "Examination status updated.";
    });
  }

  function exportCsv() {
    downloadCsv(`${exam!.title} students`, [["Student", "Email", "NIC", "School", "A/L year", "Booking status", "Booked at", "Marks", "Maximum marks", "Grade", "Result"],
      ...rows.map((row) => [row.name, row.email, row.booking?.nic ?? "", row.booking?.school ?? "", String(row.booking?.alExamYear ?? ""),
        row.booking ? bookingNames[row.booking.status] : "Not enrolled", row.booking?.bookedAt ?? "",
        row.result ? String(row.result.marksObtained) : "", String(exam!.maxMarks), row.result?.grade ?? "",
        row.result ? (row.result.status === "PUBLISHED" ? "Published" : "Draft") : "Pending"])]);
  }

  return <>
    {back}
    <div className="mt-3 flex flex-wrap items-center gap-3">
      <h1 className="break-words font-display text-3xl text-navy-900">{exam.title}</h1>
      <ExamStatus status={exam.status} />
    </div>
    {cancelled && <p role="status" className="mt-3 rounded-lg border border-red-200 bg-red-50 p-3 text-sm text-red-800">This examination was cancelled. Booking history is kept, no new bookings are accepted and marks cannot be entered.</p>}

    <section className={sectionClass} aria-label="Examination information">
      <h2 className="text-lg font-semibold text-navy-900">Examination information</h2>
      <dl className="mt-3 grid gap-4 text-sm sm:grid-cols-2 lg:grid-cols-4">
        {([["Subject", exam.subjectName ?? "General"], ["Audience", describeAudience(exam)], ["Starts", moment(exam.startsAt)], ["Ends", moment(exam.endsAt)],
          ["Venue", exam.venue], ["Enrolment opens", exam.bookingOpensAt ? moment(exam.bookingOpensAt) : "When published"],
          ["Enrolment closes", moment(exam.bookingClosesAt ?? exam.startsAt)], ["Maximum marks", String(exam.maxMarks)]] as const).map(([term, value]) =>
          <div key={term}><dt className="text-slate-600">{term}</dt><dd className="font-medium text-slate-900">{value}</dd></div>)}
      </dl>
      {exam.description && <p className="mt-3 whitespace-pre-wrap text-sm text-slate-700">{exam.description}</p>}
      {(exam.status === "DRAFT" || exam.status === "PUBLISHED") && <div className="mt-4 flex flex-wrap gap-2">
        <button type="button" className={secondaryButton} aria-expanded={editing} onClick={() => { setSaved(null); setEditing(!editing); }}>{editing ? "Close editor" : "Edit examination"}</button>
        {exam.status === "DRAFT" && <button type="button" disabled={busy} className={primaryButton} onClick={() => changeStatus("PUBLISHED")}>Publish</button>}
        {exam.status === "PUBLISHED" && <>
          <button type="button" disabled={busy} className={secondaryButton} onClick={() => changeStatus("DRAFT")}>Return to draft</button>
          <button type="button" disabled={busy} className={secondaryButton} onClick={() => changeStatus("COMPLETED", `Mark “${exam.title}” completed? Its details can no longer be edited. Marks can still be entered.`)}>Mark completed</button>
        </>}
        <button type="button" disabled={busy} className={dangerButton} onClick={() => changeStatus("CANCELLED", `Cancel “${exam.title}”? This cannot be undone.`)}>Cancel examination</button>
      </div>}
      <Notice feedback={feedback} />
      <Notice feedback={saved} />
      {editing && <ExamForm exam={exam} subjects={subjects.data ?? []} onCancel={() => setEditing(false)}
        onSaved={(text) => { setSaved({ text, failed: false }); setEditing(false); exams.reload(); eligible.reload(); }} />}
    </section>

    <section aria-label="Booking statistics" className="mt-6 grid grid-cols-2 gap-3 lg:grid-cols-4">
      <StatCard label="Enrolled" value={loaded ? enrolled.length : "…"} hint={`Capacity ${exam.capacity}`} />
      <StatCard label="Seats left" value={loaded ? Math.max(0, exam.capacity - enrolled.length) : "…"} hint={loaded ? `${rows.filter((row) => row.booking?.status === "CANCELLED").length} cancelled bookings` : undefined} />
      <StatCard label="Marks pending" value={loaded ? pending : "…"} hint={loaded ? `${scores.length} entered, ${published} published` : undefined} />
      <StatCard label="Average mark" value={scores.length ? (scores.reduce((a, b) => a + b, 0) / scores.length).toFixed(1) : "—"} hint={`Out of ${exam.maxMarks}`} />
    </section>

    <section className={sectionClass}>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-semibold text-navy-900">Enrolled students{loaded && ` (${enrolled.length})`}</h2>
        <div className="flex flex-wrap gap-2">
          <button type="button" className={secondaryButton} onClick={reload}>Refresh list</button>
          <button type="button" className={secondaryButton} disabled={!loaded || rows.length === 0} onClick={exportCsv}>Export students and results (CSV)</button>
        </div>
      </div>
      <p className="mt-1 text-sm text-slate-600">Marks can be entered before or after the examination date. Students see them only once published.</p>
      <div className="mt-3 flex flex-col gap-3 sm:flex-row">
        <SearchBox label="Search students" value={query} onChange={setQuery} placeholder="Search by name, email, NIC or school" />
        <select aria-label="Filter students" value={filter} onChange={(event) => setFilter(event.target.value)} className={`${inputClass} sm:w-56`}>
          <option value="">All students</option>
          <option value="pending">Marks pending</option>
          <option value="entered">Marks entered</option>
          <option value="cancelled">Cancelled bookings</option>
        </select>
      </div>
      <LoadState loading={bookings.loading || results.loading} error={bookings.error || results.error} onRetry={reload} what="students" />
      {loaded && shown.length === 0 && <p className="mt-4 text-sm text-slate-600">{rows.length === 0 ? "No students have enrolled yet." : "No students match."}</p>}
      {loaded && <ul className="mt-3 divide-y divide-slate-200">
        {shown.map((row) => <StudentRow key={`${row.email}|${row.result?.marksObtained}|${row.result?.grade}|${row.result?.status}`} row={row} exam={exam} started={started} base={base} onChanged={reload} />)}
      </ul>}
    </section>

    {!cancelled && <details className={sectionClass}>
      <summary className="cursor-pointer text-base font-semibold text-navy-900">Add marks for a student who did not enrol</summary>
      <AddResult exam={exam} students={others} base={base} onSaved={reload} />
    </details>}
  </>;
}

/** Saves marks, asking first when the student will be able to see them. */
function saveResult(base: string, exam: Examination, email: string, marks: number, grade: string | null, publish: boolean) {
  if (publish && !window.confirm(`Publish ${marks} marks for ${email} in “${exam.title}”? The student will be able to see it.`)) return null;
  return send(`${base}/results`, "POST", { studentEmail: email, marksObtained: marks, grade, publish });
}

function StudentRow({ row, exam, started, base, onChanged }: { row: Row; exam: Examination; started: boolean; base: string; onChanged: () => void }) {
  const { busy, feedback, run } = useAction();
  const [marks, setMarks] = useState(row.result ? String(row.result.marksObtained) : "");
  const [grade, setGrade] = useState(row.result?.grade ?? "");
  const published = row.result?.status === "PUBLISHED";
  const editable = exam.status !== "CANCELLED" && (seated(row) || row.result !== null);

  function submit(event: FormEvent) {
    event.preventDefault();
    const publish = ((event.nativeEvent as SubmitEvent).submitter as HTMLButtonElement).value === "publish";
    const request = saveResult(base, exam, row.email, Number(marks), grade, publish);
    if (!request) return;
    void run(async () => { await request; onChanged(); return publish ? "Result published." : "Marks saved."; });
  }

  function unpublish() {
    const result = row.result!;
    void run(async () => {
      await send(`${base}/results`, "POST", { studentEmail: row.email, marksObtained: result.marksObtained, grade: result.grade, publish: false });
      onChanged();
      return "Result unpublished.";
    });
  }

  function attendance(status: string) {
    void run(async () => {
      await send(`${base}/bookings/${row.booking!.id}`, "PUT", { status });
      onChanged();
      return `Marked as ${bookingNames[status].toLowerCase()}.`;
    });
  }

  return <li className="grid gap-3 py-4 text-sm lg:grid-cols-[1.2fr_1.8fr] lg:gap-6">
    <div className="min-w-0 break-words">
      <p className="font-semibold text-navy-900">{row.name}</p>
      <p className="break-all text-slate-700">{row.email}</p>
      {row.booking && <p className="text-slate-600">NIC: {row.booking.nic ?? "—"} · {row.booking.school ?? "School not given"} · A/L {row.booking.alExamYear ?? "—"}</p>}
      <p className="mt-2 flex flex-wrap gap-2">
        <Badge tone={row.booking?.status === "CANCELLED" ? "red" : row.booking ? "blue" : "grey"}>{row.booking ? bookingNames[row.booking.status] : "Not enrolled"}</Badge>
        <Badge tone={published ? "green" : row.result ? "amber" : "grey"}>{published ? "Marks published" : row.result ? "Marks entered, not published" : "Marks pending"}</Badge>
      </p>
      {row.booking && <p className="mt-1 text-xs text-slate-600">Enrolled {moment(row.booking.bookedAt)}</p>}
    </div>
    <div>
      {editable ? <form aria-label={`Marks for ${row.email}`} onSubmit={submit} className="grid items-start gap-3 sm:grid-cols-[1fr_7rem]">
        <Field label={`Marks (out of ${exam.maxMarks})`}><input required type="number" min={0} max={exam.maxMarks} step="0.01" disabled={published} value={marks} onChange={(event) => setMarks(event.target.value)} className={inputClass} /></Field>
        <Field label="Grade"><input maxLength={20} disabled={published} value={grade} onChange={(event) => setGrade(event.target.value)} placeholder="A" className={inputClass} /></Field>
        <div className="flex flex-wrap items-center gap-2 sm:col-span-2">
          {published ? <>
            <button type="button" disabled={busy} aria-label={`Unpublish result for ${row.email}`} className={secondaryButton} onClick={unpublish}>Unpublish</button>
            <span className="text-slate-600">Unpublish to change the marks.</span>
          </> : <>
            <button disabled={busy} value="draft" aria-label={`Save marks for ${row.email}`} className={secondaryButton}>Save marks</button>
            <button disabled={busy} value="publish" aria-label={`Publish result for ${row.email}`} className={primaryButton}>Save and publish</button>
          </>}
        </div>
      </form> : <p className="text-slate-600">{exam.status === "CANCELLED" ? (row.result ? `Recorded before cancellation: ${row.result.marksObtained}/${row.result.maxMarks}` : "No marks: the examination was cancelled.") : "No marks: this booking was cancelled."}</p>}
      {started && exam.status !== "CANCELLED" && seated(row) && <div className="mt-2 flex flex-wrap gap-2">
        <button type="button" disabled={busy || row.booking!.status === "ATTENDED"} aria-label={`Mark ${row.name} attended`} className={secondaryButton} onClick={() => attendance("ATTENDED")}>Sat the paper</button>
        <button type="button" disabled={busy || row.booking!.status === "ABSENT"} aria-label={`Mark ${row.name} absent`} className={secondaryButton} onClick={() => attendance("ABSENT")}>Absent</button>
      </div>}
      <Notice feedback={feedback} />
    </div>
  </li>;
}

function AddResult({ exam, students, base, onSaved }: { exam: Examination; students: Eligible[]; base: string; onSaved: () => void }) {
  const { busy, feedback, run } = useAction();
  const [email, setEmail] = useState("");
  const [marks, setMarks] = useState("");
  const [grade, setGrade] = useState("");

  function submit(event: FormEvent) {
    event.preventDefault();
    const publish = ((event.nativeEvent as SubmitEvent).submitter as HTMLButtonElement).value === "publish";
    const request = saveResult(base, exam, email, Number(marks), grade, publish);
    if (!request) return;
    void run(async () => { await request; setEmail(""); setMarks(""); setGrade(""); onSaved(); return publish ? "Result published." : "Marks saved."; });
  }

  return <form aria-label="Add marks without a booking" onSubmit={submit} className="mt-4 grid items-start gap-3 sm:grid-cols-2 lg:grid-cols-4">
    <Field label="Student" hint={students.length === 0 ? "No other active student matches this audience." : undefined}><select required value={email} onChange={(event) => setEmail(event.target.value)} className={inputClass}>
      <option value="">Select a student</option>
      {students.map((student) => <option key={student.email} value={student.email}>{student.firstName} {student.lastName} ({student.email})</option>)}
    </select></Field>
    <Field label={`Marks (out of ${exam.maxMarks})`}><input required type="number" min={0} max={exam.maxMarks} step="0.01" value={marks} onChange={(event) => setMarks(event.target.value)} className={inputClass} /></Field>
    <Field label="Grade"><input maxLength={20} value={grade} onChange={(event) => setGrade(event.target.value)} placeholder="A" className={inputClass} /></Field>
    <div className="flex flex-wrap gap-2 sm:col-span-2 lg:col-span-4">
      <button disabled={busy} value="draft" className={secondaryButton}>Save marks</button>
      <button disabled={busy} value="publish" className={primaryButton}>Save and publish</button>
    </div>
    <div className="sm:col-span-2 lg:col-span-4"><Notice feedback={feedback} /></div>
  </form>;
}
