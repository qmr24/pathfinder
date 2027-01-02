"use client";

import { FormEvent } from "react";
import { send } from "@/lib/client/api";
import { inputClass, labelClass, LoadState, Notice, primaryButton, secondaryButton, useAction, useLoad } from "@/components/ui";

type MarkRow = {
  studentProfileId: string; firstName: string; lastName: string; markId: string | null;
  marksObtained: number | null; grade: string | null; status: string; remarks: string | null;
};

export default function AdminAssessmentMarks({ assessmentId, maxMarks }: { assessmentId: string; maxMarks: number }) {
  const { data: rows, error, loading, reload } = useLoad<MarkRow[]>(`/api/admin/assessments/${assessmentId}/marks`);
  const { busy, feedback, run } = useAction();

  function save(event: FormEvent<HTMLFormElement>, row: MarkRow) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    void run(async () => {
      await send(`/api/admin/assessments/${assessmentId}/marks/${row.studentProfileId}`, "PUT",
        { marksObtained: Number(data.get("marks")), grade: data.get("grade"), remarks: data.get("remarks") });
      reload();
      return `Draft mark saved for ${row.firstName} ${row.lastName}.`;
    });
  }

  function publish(published: boolean) {
    const question = published
      ? "Publish all saved marks for this assessment? Students will be able to see them."
      : "Unpublish these marks? Students will no longer see them.";
    if (!window.confirm(question)) return;
    void run(async () => {
      const result = await send<{ updatedCount: number }>(`/api/admin/assessments/${assessmentId}/publication`, "PUT", { published });
      reload();
      return `${published ? "Published" : "Unpublished"} ${result.updatedCount} marks.`;
    });
  }

  const saved = rows?.some((row) => row.markId) ?? false;

  return <div className="mt-4 rounded-lg bg-gray-50 p-3 sm:p-4">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <p className="text-sm font-medium text-navy-900">Students in this assessment · marks out of {maxMarks}</p>
      <div className="flex gap-2">
        <button type="button" disabled={busy || !saved} onClick={() => publish(true)} className={primaryButton}>Publish marks</button>
        <button type="button" disabled={busy || !saved} onClick={() => publish(false)} className={secondaryButton}>Unpublish</button>
      </div>
    </div>
    <p className="mt-2 text-sm text-gray-600">Marks: a number from 0 to {maxMarks}, up to two decimal places. Grade and remarks are optional. Students see nothing until you publish.</p>
    <Notice feedback={feedback} />
    <LoadState loading={loading} error={error} onRetry={reload} what="the student roster" />
    <div className="mt-3 space-y-3">
      {rows?.map((row) => {
        const name = `${row.firstName} ${row.lastName}`;
        const locked = row.status === "PUBLISHED";
        return <form key={row.studentProfileId} aria-label={`Mark for ${name}`} onSubmit={(event) => save(event, row)} className="grid gap-2 border-t border-gray-200 pt-3 sm:grid-cols-[1fr_6rem_5rem_1fr_auto] sm:items-end">
          <p className="text-sm text-gray-800">{name}<span className="block text-xs text-gray-600">{row.status === "MISSING" ? "Not entered" : row.status === "PUBLISHED" ? "Published" : "Draft"}</span></p>
          <label className={labelClass}>Marks<input name="marks" required disabled={locked} type="number" min="0" max={maxMarks} step="0.01" defaultValue={row.marksObtained ?? ""} className={inputClass} /></label>
          <label className={labelClass}>Grade<input name="grade" disabled={locked} maxLength={20} defaultValue={row.grade ?? ""} placeholder="A" className={inputClass} /></label>
          <label className={labelClass}>Remarks<input name="remarks" disabled={locked} maxLength={5000} defaultValue={row.remarks ?? ""} className={inputClass} /></label>
          <button disabled={busy || locked} className={secondaryButton}>Save draft</button>
        </form>;
      })}
      {rows?.length === 0 && <p className="text-sm text-gray-600">No students match this assessment’s audience. Check their batch and subject enrolments.</p>}
    </div>
  </div>;
}
