"use client";

import { useEffect, useState } from "react";

type Subject = { id: string; code: string; name: string; active: boolean };
type Enrolment = { id: string; subject: Subject; active: boolean };

export default function StudentEnrolments() {
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [enrolments, setEnrolments] = useState<Enrolment[]>([]);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      fetch("/api/student/subjects", { cache: "no-store" }),
      fetch("/api/student/enrolments", { cache: "no-store" }),
    ]).then(async ([subjectResponse, enrolmentResponse]) => {
      if (!subjectResponse.ok || !enrolmentResponse.ok) throw new Error();
      setSubjects(await subjectResponse.json());
      setEnrolments(await enrolmentResponse.json());
    }).catch(() => setError("Unable to load your subjects. Refresh the page to try again."))
      .finally(() => setLoading(false));
  }, []);

  async function setActive(subjectId: string, active: boolean) {
    setBusy(subjectId);
    setError("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch("/api/student/enrolments", {
        method: "PUT",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ subjectId, active }),
      });
      if (!response.ok) throw new Error();
      const updated = (await response.json()) as Enrolment;
      setEnrolments((current) => [updated, ...current.filter((item) => item.subject.id !== subjectId)]);
    } catch {
      setError("Unable to update this enrolment. Please try again.");
    } finally {
      setBusy(null);
    }
  }

  return (
    <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
      <h2 className="text-lg font-semibold text-navy-900">Your subjects</h2>
      <p className="mt-2 text-sm text-gray-600">Choose the subjects you are currently studying.</p>
      {error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
      {loading && <p role="status" className="mt-3 text-sm text-gray-600">Loading subjects…</p>}
      <div className="mt-4 divide-y divide-gray-100">
        {subjects.map((subject) => {
          const active = enrolments.some((item) => item.subject.id === subject.id && item.active);
          return <div key={subject.id} className="flex items-center justify-between gap-4 py-3">
            <span className="text-sm text-gray-700"><strong className="text-navy-800">{subject.code}</strong> — {subject.name}{active && <span className="ml-2 rounded bg-green-50 px-2 py-0.5 text-xs text-green-800">Enrolled</span>}</span>
            <button type="button" disabled={busy === subject.id} aria-label={`${active ? "Leave subject" : "Enrol in"} ${subject.code}`} onClick={() => { if (!active || window.confirm(`Leave ${subject.code} — ${subject.name}?`)) void setActive(subject.id, !active); }} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50">
              {busy === subject.id ? "Saving…" : active ? "Leave subject" : "Enrol"}
            </button>
          </div>;
        })}
        {!loading && subjects.length === 0 && !error && <p className="py-3 text-sm text-gray-600">No active subjects are available.</p>}
      </div>
    </section>
  );
}
