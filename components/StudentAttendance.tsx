"use client";

import { LoadState, useLoad } from "@/components/ui";

type Attendance = {
  subjects: { code: string; name: string; present: number; late: number; absent: number; excused: number; percentage: number | null }[];
  records: { date: string; subjectCode: string; title: string; status: string }[];
};

const labels: Record<string, string> = { PRESENT: "Present", LATE: "Late", ABSENT: "Absent", EXCUSED: "Excused" };

export default function StudentAttendance() {
  const { data, error, loading, reload } = useLoad<Attendance>("/api/student/attendance");

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Your attendance</h2>
    <LoadState loading={loading} error={error} onRetry={reload} what="attendance" />
    {data?.records.length === 0 && <p className="mt-3 text-sm text-gray-600">No attendance has been recorded yet.</p>}
    <ul className="mt-3 divide-y divide-gray-100">
      {data?.subjects.map((subject) => <li key={subject.code} className="py-2 text-sm text-gray-700">
        <span className="font-medium text-navy-900">{subject.code} — {subject.name}: {subject.percentage === null ? "no counted classes" : `${subject.percentage}%`}</span>
        <span className="block">{subject.present} present, {subject.late} late, {subject.absent} absent, {subject.excused} excused</span>
      </li>)}
    </ul>
    {data && data.records.length > 0 && <details className="mt-3 text-sm">
      <summary className="cursor-pointer font-medium text-navy-800">Class by class</summary>
      <ul className="mt-2 divide-y divide-gray-100">
        {data.records.map((record) => <li key={`${record.date}-${record.subjectCode}-${record.title}`} className="py-2 text-gray-700">
          {record.date} · {record.subjectCode} · {record.title}: {labels[record.status]}
        </li>)}
      </ul>
    </details>}
  </section>;
}
