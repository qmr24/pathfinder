"use client";

import Link from "next/link";
import { useState } from "react";
import { Examination, ExamStatus, moment, statusNames } from "@/lib/client/exams";
import { describeAudience, Subject } from "@/components/AudienceFields";
import ExamForm from "@/components/ExamForm";
import { inputClass, LoadState, matches, Notice, SearchBox, sectionClass, useLoad } from "@/components/ui";

export default function AdminExaminations() {
  const exams = useLoad<Examination[]>("/api/admin/examinations");
  const subjects = useLoad<Subject[]>("/api/admin/subjects");
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("");
  const [saved, setSaved] = useState("");
  const shown = exams.data?.filter((exam) => (!status || exam.status === status) && matches(query, exam.title, exam.venue, exam.subjectName)) ?? [];

  return <>
    <section className={sectionClass}>
      <h2 className="text-xl font-semibold text-navy-900">Examinations</h2>
      <p className="mt-1 text-sm text-slate-600">Choose “Manage” to see who enrolled, enter marks and export the list.</p>
      <div className="mt-4 flex flex-col gap-3 sm:flex-row">
        <SearchBox label="Search examinations" value={query} onChange={setQuery} placeholder="Search by name, subject or venue" />
        <select aria-label="Filter examination status" value={status} onChange={(event) => setStatus(event.target.value)} className={`${inputClass} sm:w-48`}>
          <option value="">All statuses</option>
          {Object.entries(statusNames).map(([value, name]) => <option key={value} value={value}>{name}</option>)}
        </select>
      </div>
      <LoadState loading={exams.loading} error={exams.error} onRetry={exams.reload} what="examinations" />
      {exams.data && shown.length === 0 && <p className="mt-4 text-sm text-slate-600">{exams.data.length === 0 ? "No examinations yet. Create the first one below." : "No examinations match."}</p>}
      <ul className="mt-2 divide-y divide-slate-200">
        {shown.map((exam) => <li key={exam.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
          <div className="min-w-0 break-words">
            <p className="font-semibold text-navy-900">{exam.title} <ExamStatus status={exam.status} /></p>
            <p className="text-slate-600">{moment(exam.startsAt)} · {exam.venue} · {describeAudience(exam)}</p>
          </div>
          <Link href={`/admin/examinations/${exam.id}`} aria-label={`Manage ${exam.title}`} className="btn-secondary">Manage</Link>
        </li>)}
      </ul>
    </section>
    <section className={sectionClass}>
      <h2 className="text-xl font-semibold text-navy-900">Create an examination</h2>
      <Notice feedback={saved ? { text: saved, failed: false } : null} />
      <ExamForm subjects={subjects.data ?? []} onSaved={(message) => { setSaved(message); exams.reload(); }} />
    </section>
  </>;
}
