"use client";

import { Field, inputClass } from "@/components/ui";

export type Subject = { id: string; code: string; name: string; active: boolean };
export type Audience = "ALL" | "BATCH" | "SUBJECT_BATCH" | "SUBJECT";
export type Target = { audience: Audience; subjectId: string; batchYear: string };

const choices: Record<Audience, [string, string]> = {
  ALL: ["All students", "Every signed-in student can see this, whatever their batch or subjects."],
  BATCH: ["One batch", "Only students whose A/L examination year is the chosen batch."],
  SUBJECT_BATCH: ["One subject in one batch", "Only students of the chosen batch who are enrolled in the chosen subject."],
  SUBJECT: ["One subject, every batch", "Every student enrolled in the chosen subject."],
};

const thisYear = new Date().getFullYear();

export function describeAudience(item: { audience: Audience; batchYear: number | null; subjectName?: string | null }) {
  const subject = item.subjectName ?? "its subject";
  switch (item.audience) {
    case "BATCH": return `${item.batchYear} batch`;
    case "SUBJECT_BATCH": return `${subject}, ${item.batchYear} batch`;
    case "SUBJECT": return `${subject}, every batch`;
    default: return "All students";
  }
}

/** What the API expects for the chosen audience. */
export function targetBody(target: Target) {
  const needsBatch = target.audience === "BATCH" || target.audience === "SUBJECT_BATCH";
  return { audience: target.audience, subjectId: target.subjectId || null, batchYear: needsBatch ? Number(target.batchYear) : null };
}

/**
 * Chooses who something is for. With `fixedSubject` the subject is chosen elsewhere
 * (assessments), so only the audience and batch are asked.
 */
export default function AudienceFields({ value, onChange, subjects = [], fixedSubject = false, options = ["ALL", "BATCH", "SUBJECT_BATCH"] }: {
  value: Target; onChange: (next: Target) => void; subjects?: Subject[]; fixedSubject?: boolean; options?: Audience[];
}) {
  const needsBatch = value.audience === "BATCH" || value.audience === "SUBJECT_BATCH";
  const needsSubject = value.audience === "SUBJECT_BATCH" || value.audience === "SUBJECT";
  const shown = options.includes(value.audience) ? options : [...options, value.audience];
  const years = Array.from({ length: 9 }, (_, index) => String(thisYear - 3 + index));
  if (value.batchYear && !years.includes(value.batchYear)) years.unshift(value.batchYear);

  return <>
    <Field label="Who is this for?" hint={choices[value.audience][1]}>
      <select required value={value.audience} onChange={(event) => onChange({ ...value, audience: event.target.value as Audience })} className={inputClass}>
        {shown.map((option) => <option key={option} value={option}>{choices[option][0]}</option>)}
      </select>
    </Field>
    {!fixedSubject && <Field label="Subject" hint={needsSubject ? "Students must be enrolled in this subject." : "Shown to students as a label. It does not limit who can see this."}>
      <select required={needsSubject} value={value.subjectId} onChange={(event) => onChange({ ...value, subjectId: event.target.value })} className={inputClass}>
        <option value="">{needsSubject ? "Choose a subject" : "No particular subject"}</option>
        {subjects.filter((subject) => subject.active || subject.id === value.subjectId).map((subject) => <option key={subject.id} value={subject.id}>{subject.code} — {subject.name}</option>)}
      </select>
    </Field>}
    {needsBatch && <Field label="Batch" hint="The students’ A/L examination year, for example 2027.">
      <select required value={value.batchYear} onChange={(event) => onChange({ ...value, batchYear: event.target.value })} className={inputClass}>
        <option value="">Choose a batch</option>
        {years.map((year) => <option key={year} value={year}>{year}</option>)}
      </select>
    </Field>}
  </>;
}
