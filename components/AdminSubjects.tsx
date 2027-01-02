"use client";

import { FormEvent, useState } from "react";
import { send } from "@/lib/client/api";
import { Badge, Field, inputClass, LoadState, matches, Notice, primaryButton, RequiredNote, SearchBox, secondaryButton, sectionClass, useAction, useLoad } from "@/components/ui";

type Subject = { id: string; code: string; name: string; description?: string | null; active: boolean };

export default function AdminSubjects() {
  const subjects = useLoad<Subject[]>("/api/admin/subjects");
  const { busy, feedback, run } = useAction();
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [editing, setEditing] = useState<Subject | null>(null);
  const [query, setQuery] = useState("");
  const shown = subjects.data?.filter((subject) => matches(query, subject.code, subject.name)) ?? [];

  function clear() { setEditing(null); setCode(""); setName(""); }

  function save(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      await send(editing ? `/api/admin/subjects/${editing.id}` : "/api/admin/subjects", editing ? "PUT" : "POST",
        { code, name, description: editing?.description ?? null });
      const text = editing ? "Subject updated." : "Subject created.";
      clear();
      subjects.reload();
      return text;
    });
  }

  function toggle(subject: Subject) {
    void run(async () => {
      await send(`/api/admin/subjects/${subject.id}`, "PATCH", { active: !subject.active });
      subjects.reload();
      return subject.active ? "Subject deactivated." : "Subject activated.";
    });
  }

  return <section className={sectionClass}>
    <h2 className="text-xl font-semibold text-navy-900">Subjects</h2>
    <p className="mt-1 text-sm text-slate-600">Students enrol in active subjects. Examinations and resources can be aimed at them.</p>
    <RequiredNote />
    <Notice feedback={feedback} />
    <form onSubmit={save} className="mt-3 grid items-start gap-4 sm:grid-cols-2">
      <Field label="Subject code" hint="A short unique code, for example ACC."><input required maxLength={20} value={code} onChange={(event) => setCode(event.target.value)} placeholder="ACC" className={inputClass} /></Field>
      <Field label="Subject name" hint="The full name students see."><input required maxLength={150} value={name} onChange={(event) => setName(event.target.value)} placeholder="Accounting" className={inputClass} /></Field>
      <div className="flex gap-2 sm:col-span-2">
        <button disabled={busy} className={primaryButton}>{editing ? "Save subject" : "Add subject"}</button>
        {editing && <button type="button" onClick={clear} className={secondaryButton}>Cancel</button>}
      </div>
    </form>
    <div className="mt-6"><SearchBox label="Search subjects" value={query} onChange={setQuery} placeholder="Search by code or name" /></div>
    <LoadState loading={subjects.loading} error={subjects.error} onRetry={subjects.reload} what="subjects" />
    <ul className="mt-2 divide-y divide-slate-200">
      {shown.map((subject) => <li key={subject.id} className="flex flex-wrap items-center justify-between gap-2 py-3 text-sm">
        <span className="min-w-0 break-words"><strong className="text-navy-800">{subject.code}</strong> — {subject.name} <Badge tone={subject.active ? "green" : "grey"}>{subject.active ? "Active" : "Inactive"}</Badge></span>
        <span className="flex gap-2">
          <button type="button" disabled={busy} aria-label={`Edit ${subject.code}`} onClick={() => { setEditing(subject); setCode(subject.code); setName(subject.name); }} className={secondaryButton}>Edit</button>
          <button type="button" disabled={busy} aria-label={`${subject.active ? "Deactivate" : "Activate"} ${subject.code}`} onClick={() => toggle(subject)} className={secondaryButton}>{subject.active ? "Deactivate" : "Activate"}</button>
        </span>
      </li>)}
    </ul>
    {subjects.data && shown.length === 0 && <p className="py-3 text-sm text-slate-600">{subjects.data.length === 0 ? "No subjects have been created." : "No subjects match."}</p>}
  </section>;
}
