"use client";

import { FormEvent, useState } from "react";
import { send } from "@/lib/client/api";
import { dangerButton, inputClass, labelClass, LoadState, Notice, primaryButton, secondaryButton, useAction, useLoad } from "@/components/ui";

type Subject = { id: string; code: string; name: string };
type Session = { id: string; date: string; title: string; marked: number };
type Entry = { studentProfileId: string; name: string; email: string; status: string | null };

const statuses = [["PRESENT", "Present"], ["LATE", "Late"], ["ABSENT", "Absent"], ["EXCUSED", "Excused"]] as const;
const today = () => new Date().toLocaleDateString("en-CA", { timeZone: "Asia/Colombo" });

export default function AdminAttendance() {
  const subjects = useLoad<Subject[]>("/api/admin/subjects");
  const [subjectId, setSubjectId] = useState("");
  const [sessionId, setSessionId] = useState("");
  const [date, setDate] = useState(today);
  const [title, setTitle] = useState("Class");
  const sessions = useLoad<Session[]>(subjectId ? `/api/admin/attendance?subjectId=${subjectId}` : null);
  const { busy, feedback, run } = useAction();
  const selected = sessions.data?.find((item) => item.id === sessionId);

  function create(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      const created = await send<Session>("/api/admin/attendance", "POST", { subjectId, date, title });
      setSessionId(created.id);
      sessions.reload();
      return "Class added. Mark the students below.";
    });
  }

  function remove(session: Session) {
    if (!window.confirm(`Delete “${session.title}” on ${session.date} and its attendance?`)) return;
    void run(async () => {
      await send(`/api/admin/attendance/${session.id}`, "DELETE");
      setSessionId("");
      sessions.reload();
      return "Class deleted.";
    });
  }

  return <section className="mt-6 rounded-xl border border-gray-200 bg-white p-4 sm:p-6">
    <h2 className="text-xl font-semibold text-navy-900">Class attendance</h2>
    <p className="mt-2 text-sm text-gray-600">Choose a subject, add the class, then mark each student. Late counts as attending; excused classes are left out of the percentage.</p>
    <LoadState loading={subjects.loading} error={subjects.error} onRetry={subjects.reload} what="subjects" />
    {subjects.data?.length === 0 && <p className="mt-3 text-sm text-gray-600">Add a subject first.</p>}
    {subjects.data && subjects.data.length > 0 && <label className={`${labelClass} mt-3 sm:max-w-md`}>Subject
      <select value={subjectId} onChange={(event) => { setSubjectId(event.target.value); setSessionId(""); }} className={inputClass}>
        <option value="">Select a subject</option>
        {subjects.data.map((subject) => <option key={subject.id} value={subject.id}>{subject.code} — {subject.name}</option>)}
      </select>
    </label>}
    {subjectId && <form aria-label="Add a class" onSubmit={create} className="mt-4 grid gap-3 sm:grid-cols-3 sm:items-end">
      <label className={labelClass}>Class date<input required type="date" max={today()} value={date} onChange={(event) => setDate(event.target.value)} className={inputClass} /></label>
      <label className={labelClass}>Class name<input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} className={inputClass} /></label>
      <button disabled={busy} className={primaryButton}>Add class</button>
    </form>}
    <Notice feedback={feedback} />
    {subjectId && <div className="mt-4">
      <LoadState loading={sessions.loading} error={sessions.error} onRetry={sessions.reload} what="classes" />
      {sessions.data?.length === 0 && <p className="text-sm text-gray-600">No classes recorded for this subject.</p>}
      <ul className="divide-y divide-gray-100">
        {sessions.data?.map((session) => <li key={session.id} className="flex flex-wrap items-center justify-between gap-2 py-2 text-sm">
          <span>{session.date} · {session.title}</span>
          <span className="flex gap-2">
            <button type="button" aria-pressed={session.id === sessionId} aria-label={`Mark attendance for ${session.title} on ${session.date}`} className={secondaryButton} onClick={() => setSessionId(session.id)}>Mark attendance</button>
            <button type="button" disabled={busy} aria-label={`Delete ${session.title} on ${session.date}`} className={dangerButton} onClick={() => remove(session)}>Delete</button>
          </span>
        </li>)}
      </ul>
    </div>}
    {selected && <Roster key={selected.id} session={selected} />}
  </section>;
}

function Roster({ session }: { session: Session }) {
  const url = `/api/admin/attendance/${session.id}`;
  const { data, error, loading, reload } = useLoad<Entry[]>(url);
  const [changes, setChanges] = useState<Record<string, string>>({});
  const { busy, feedback, run } = useAction();

  function save(event: FormEvent) {
    event.preventDefault();
    const entries = (data ?? []).map((entry) => ({ studentProfileId: entry.studentProfileId, status: changes[entry.studentProfileId] ?? entry.status }))
      .filter((entry) => entry.status);
    void run(async () => {
      await send(url, "PUT", { entries });
      reload();
      return `Attendance saved for ${entries.length} student${entries.length === 1 ? "" : "s"}.`;
    });
  }

  return <form aria-label="Attendance register" onSubmit={save} className="mt-4 border-t border-gray-100 pt-4">
    <h3 className="font-medium text-navy-900">Register: {session.title}, {session.date}</h3>
    <LoadState loading={loading} error={error} onRetry={reload} what="the register" />
    {data?.length === 0 && <p className="py-3 text-sm text-gray-600">No active students are enrolled in this subject. Assign them under Students.</p>}
    <ul className="divide-y divide-gray-100">
      {data?.map((entry) => <li key={entry.studentProfileId} className="flex flex-wrap items-center justify-between gap-2 py-2 text-sm">
        <span className="min-w-0 break-all">{entry.name} ({entry.email})</span>
        <select aria-label={`Attendance for ${entry.name}`} value={changes[entry.studentProfileId] ?? entry.status ?? ""}
          onChange={(event) => setChanges({ ...changes, [entry.studentProfileId]: event.target.value })} className="rounded border border-gray-300 bg-white px-3 py-2 text-sm">
          <option value="" disabled>Not marked</option>
          {statuses.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </li>)}
    </ul>
    <Notice feedback={feedback} />
    {data && data.length > 0 && <button disabled={busy} className={`${primaryButton} mt-3`}>Save attendance</button>}
  </form>;
}
