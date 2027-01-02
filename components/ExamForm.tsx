"use client";

import { FormEvent, useState } from "react";
import { send, toLocalInput } from "@/lib/client/api";
import { Examination, statusNames } from "@/lib/client/exams";
import AudienceFields, { Subject, Target, targetBody } from "@/components/AudienceFields";
import { Field, inputClass, Notice, primaryButton, RequiredNote, secondaryButton, useAction } from "@/components/ui";

const empty = { title: "", description: "", date: "", startTime: "", endTime: "", venue: "", capacity: "100", maxMarks: "100", bookingOpensAt: "", bookingClosesAt: "" };

/** Which statuses the backend accepts next. Cancelling is a separate, confirmed button. */
const next: Record<string, string[]> = { DRAFT: ["PUBLISHED"], PUBLISHED: ["DRAFT", "COMPLETED"] };

function duration(start: string, end: string) {
  const [startHour, startMinute] = start.split(":").map(Number);
  const [endHour, endMinute] = end.split(":").map(Number);
  const minutes = endHour * 60 + endMinute - startHour * 60 - startMinute;
  return minutes > 0 ? `Lasts ${Math.floor(minutes / 60)} h ${minutes % 60} min.` : "Must be later than the start time.";
}

function fields(exam?: Examination) {
  if (!exam) return empty;
  const starts = toLocalInput(exam.startsAt);
  return { title: exam.title, description: exam.description ?? "", venue: exam.venue, date: starts.slice(0, 10), startTime: starts.slice(11, 16), endTime: toLocalInput(exam.endsAt).slice(11, 16),
    capacity: String(exam.capacity), maxMarks: String(exam.maxMarks), bookingOpensAt: toLocalInput(exam.bookingOpensAt), bookingClosesAt: toLocalInput(exam.bookingClosesAt) };
}

/** Creates an examination, or edits the one given. */
export default function ExamForm({ exam, subjects, onSaved, onCancel }: { exam?: Examination; subjects: Subject[]; onSaved: (message: string) => void; onCancel?: () => void }) {
  const [form, setForm] = useState(() => fields(exam));
  const [status, setStatus] = useState(exam?.status ?? "DRAFT");
  const [target, setTarget] = useState<Target>(() => exam
    ? { audience: exam.audience, subjectId: exam.subjectId ?? "", batchYear: exam.batchYear ? String(exam.batchYear) : "" }
    : { audience: "ALL", subjectId: "", batchYear: "" });
  const { busy, feedback, run } = useAction();
  const set = (name: keyof typeof empty) => (event: { target: { value: string } }) => setForm({ ...form, [name]: event.target.value });
  const statuses = exam ? [exam.status, ...(next[exam.status] ?? [])] : ["DRAFT", "PUBLISHED"];

  function submit(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      const { date, startTime, endTime, ...rest } = form;
      // The form edits one day. An examination already stored across several days keeps its length.
      const day = (iso: string) => new Date(`${toLocalInput(iso).slice(0, 10)}T00:00`).getTime();
      const extraDays = exam ? Math.round((day(exam.endsAt) - day(exam.startsAt)) / 86_400_000) : 0;
      const ends = new Date(`${date}T${endTime}`);
      ends.setDate(ends.getDate() + extraDays);
      const saved = await send<Examination>(exam ? `/api/admin/examinations/${exam.id}` : "/api/admin/examinations", exam ? "PUT" : "POST", {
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
      let message = exam ? "Examination updated." : status === "DRAFT" ? "Examination created as a draft. Publish it so students can see it." : "Examination created and published.";
      if (status !== saved.status) {
        try {
          await send(`/api/admin/examinations/${saved.id}/status`, "PUT", { status });
        } catch (error) {
          message = `The details were saved, but the status is still ${statusNames[saved.status]?.toLowerCase()}. ${error instanceof Error ? error.message : ""}`;
        }
      }
      if (!exam) { setForm(empty); setStatus("DRAFT"); setTarget({ audience: "ALL", subjectId: "", batchYear: "" }); }
      onSaved(message);
      return "";
    });
  }

  return <form aria-label={exam ? "Edit examination" : "New examination"} onSubmit={submit} className="mt-4 grid items-start gap-4 sm:grid-cols-2 lg:grid-cols-3">
    <div className="sm:col-span-2 lg:col-span-3"><RequiredNote /></div>
    <Field label="Examination name" className="sm:col-span-2 lg:col-span-3"><input required maxLength={200} value={form.title} onChange={set("title")} placeholder="Accounting term test 1" className={inputClass} /></Field>
    <Field label="Description" className="sm:col-span-2 lg:col-span-3" hint="Syllabus covered and what to bring. Students see this."><textarea rows={3} maxLength={5000} value={form.description} onChange={set("description")} className={inputClass} /></Field>
    <AudienceFields value={target} onChange={setTarget} subjects={subjects} />
    <Field label="Examination date"><input required type="date" value={form.date} onChange={set("date")} className={inputClass} /></Field>
    <Field label="Start time"><input required type="time" value={form.startTime} onChange={set("startTime")} className={inputClass} /></Field>
    <Field label="End time" hint={form.startTime && form.endTime ? duration(form.startTime, form.endTime) : undefined}><input required type="time" value={form.endTime} onChange={set("endTime")} className={inputClass} /></Field>
    <Field label="Venue"><input required maxLength={255} value={form.venue} onChange={set("venue")} placeholder="Main hall" className={inputClass} /></Field>
    <Field label="Maximum capacity" hint="The most students who can enrol."><input required type="number" min={1} value={form.capacity} onChange={set("capacity")} className={inputClass} /></Field>
    <Field label="Maximum marks" hint="The total marks a student can score."><input required type="number" min={1} value={form.maxMarks} onChange={set("maxMarks")} className={inputClass} /></Field>
    <Field label="Enrolment opens" hint="Leave empty to open as soon as it is published."><input type="datetime-local" value={form.bookingOpensAt} onChange={set("bookingOpensAt")} className={inputClass} /></Field>
    <Field label="Enrolment closes" hint="Leave empty to accept enrolments until it starts."><input type="datetime-local" value={form.bookingClosesAt} onChange={set("bookingClosesAt")} className={inputClass} /></Field>
    <Field label="Examination status" hint="Students only see published examinations."><select required value={status} onChange={(event) => setStatus(event.target.value)} className={inputClass}>
      {statuses.map((value) => <option key={value} value={value}>{statusNames[value] ?? value}</option>)}
    </select></Field>
    <div className="flex flex-wrap gap-2 sm:col-span-2 lg:col-span-3">
      <button disabled={busy} className={primaryButton}>{exam ? "Update examination" : "Create examination"}</button>
      {onCancel && <button type="button" className={secondaryButton} onClick={onCancel}>Cancel edit</button>}
    </div>
    <div className="sm:col-span-2 lg:col-span-3"><Notice feedback={feedback} /></div>
  </form>;
}
