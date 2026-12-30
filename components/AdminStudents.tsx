"use client";

import { FormEvent, useEffect, useState } from "react";
import StudentAccountActions, { ManagedStudent } from "@/components/StudentAccountActions";

type Student = ManagedStudent;
type Subject = { id: string; code: string; name: string; active: boolean };
type Enrolment = { id: string; subject: Subject; active: boolean };

export default function AdminStudents() {
  const [query, setQuery] = useState("");
  const [status, setStatus] = useState("");
  const [students, setStudents] = useState<Student[]>([]);
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [selected, setSelected] = useState<Student | null>(null);
  const [enrolments, setEnrolments] = useState<Enrolment[]>([]);
  const [loading, setLoading] = useState(true);
  const [busySubject, setBusySubject] = useState<string | null>(null);
  const [message, setMessage] = useState("");

  async function loadStudents(search = query, filter = status) {
    setLoading(true);
    setMessage("");
    try {
      const params = new URLSearchParams();
      if (search.trim()) params.set("query", search.trim());
      if (filter) params.set("status", filter);
      const response = await fetch(`/api/admin/students?${params}`, { cache: "no-store" });
      const result = await response.json().catch(() => []);
      if (!response.ok) throw new Error(result.message || "Unable to load students.");
      setStudents(result as Student[]);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to load students.");
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadStudents();
    fetch("/api/admin/subjects", { cache: "no-store" }).then(async (response) => {
      if (!response.ok) throw new Error();
      setSubjects(await response.json());
    }).catch(() => setMessage("Unable to load subjects for student enrolments."));
    // Initial load only; search is submitted explicitly.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    await loadStudents(query, status);
  }

  async function showDetails(student: Student) {
    if (selected?.id === student.id) {
      setSelected(null);
      return;
    }
    setSelected(student);
    setEnrolments([]);
    setMessage("");
    try {
      const [detailResponse, enrolmentResponse] = await Promise.all([
        fetch(`/api/admin/students/${student.id}`, { cache: "no-store" }),
        fetch(`/api/admin/students/${student.id}/enrolments`, { cache: "no-store" }),
      ]);
      if (!detailResponse.ok || !enrolmentResponse.ok) throw new Error("Unable to load student details.");
      setSelected(await detailResponse.json());
      setEnrolments(await enrolmentResponse.json());
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to load student details.");
    }
  }

  async function setEnrolment(subjectId: string, active: boolean) {
    if (!selected) return;
    setBusySubject(subjectId);
    setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      if (!csrfResponse.ok) throw new Error("Unable to prepare the secure request.");
      const csrf = await csrfResponse.json();
      const response = await fetch(`/api/admin/students/${selected.id}/enrolments`, {
        method: "PUT",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ subjectId, active }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to update this enrolment.");
      setEnrolments((current) => [result as Enrolment, ...current.filter((item) => item.subject.id !== subjectId)]);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to update this enrolment.");
    } finally {
      setBusySubject(null);
    }
  }

  return <section className="mt-6 rounded-xl border border-gray-200 bg-white p-4 sm:p-6">
    <h2 className="text-lg font-semibold text-navy-900">Student management</h2>
    <p className="mt-2 text-sm text-gray-600">Search student records and manage their subject enrolments. Account approval and activation follow the existing registration workflow.</p>
    <form onSubmit={search} className="mt-4 grid gap-3 sm:grid-cols-[1fr_12rem_auto]">
      <input value={query} onChange={(event) => setQuery(event.target.value)} maxLength={100} placeholder="Search name, email, or NIC" aria-label="Search students" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <select value={status} onChange={(event) => setStatus(event.target.value)} aria-label="Filter account status" className="rounded border border-gray-300 px-3 py-2 text-sm">
        <option value="">All account statuses</option><option value="PENDING">Pending</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option><option value="ACTIVE">Active</option><option value="SUSPENDED">Suspended</option>
      </select>
      <button className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white">Search</button>
    </form>
    {message && <p role="alert" className="mt-3 text-sm text-red-700">{message}</p>}
    {loading ? <p className="mt-4 text-sm text-gray-600">Loading students…</p> : students.length === 0 ? <p className="mt-4 text-sm text-gray-600">No students match these filters.</p> :
      <div className="mt-4 divide-y divide-gray-100">
        {students.map((student) => <article key={student.id} className="py-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div><h3 className="font-medium text-navy-900">{student.firstName} {student.lastName}</h3><p className="mt-1 text-sm text-gray-600">{student.email} · {student.accountStatus}</p></div>
            <button type="button" aria-expanded={selected?.id === student.id} onClick={() => void showDetails(student)} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800">{selected?.id === student.id ? "Hide details" : "View details and subjects"}</button>
          </div>
          {selected?.id === student.id && <div className="mt-4 rounded-lg bg-gray-50 p-4">
            <dl className="grid gap-3 text-sm sm:grid-cols-2">
              <div><dt className="text-xs text-gray-600">NIC</dt><dd>{selected.nic || "—"}</dd></div>
              <div><dt className="text-xs text-gray-600">Phone</dt><dd>{selected.phoneNumber || "—"}</dd></div>
              <div><dt className="text-xs text-gray-600">School</dt><dd>{selected.school || "—"}</dd></div>
              <div><dt className="text-xs text-gray-600">A/L examination year</dt><dd>{selected.alExamYear ?? "—"}</dd></div>
              <div><dt className="text-xs text-gray-600">Date of birth</dt><dd>{selected.dateOfBirth || "—"}</dd></div>
              <div><dt className="text-xs text-gray-600">Registered</dt><dd>{new Date(selected.registeredAt).toLocaleDateString()}</dd></div>
              <div className="sm:col-span-2"><dt className="text-xs text-gray-600">Address</dt><dd>{selected.address || "—"}</dd></div>
            </dl>
            <StudentAccountActions key={selected.id} student={selected} onChange={(next) => {
              setSelected(next);
              setStudents((current) => current.map((item) => (item.id === next.id ? next : item)));
            }} />
            <h4 className="mt-5 font-medium text-navy-900">Subject enrolments</h4>
            <div className="mt-2 divide-y divide-gray-200">
              {subjects.map((subject) => {
                const enrollment = enrolments.find((item) => item.subject.id === subject.id);
                const active = enrollment?.active ?? false;
                return <div key={subject.id} className="flex items-center justify-between gap-3 py-2 text-sm">
                  <span>{subject.code} — {subject.name}{!subject.active && <span className="ml-2 text-xs text-gray-600">(inactive subject)</span>}</span>
                  <button type="button" disabled={busySubject === subject.id || (!active && !subject.active)} aria-label={`${active ? "Remove enrolment in" : enrollment ? "Reactivate" : "Assign"} ${subject.code}`} onClick={() => { if (!active || window.confirm(`Remove ${selected.firstName} from ${subject.code}?`)) void setEnrolment(subject.id, !active); }} className="rounded border border-gray-300 px-3 py-1 text-xs text-navy-800 disabled:opacity-50">{busySubject === subject.id ? "Saving…" : active ? "Remove enrolment" : enrollment ? "Reactivate" : "Assign"}</button>
                </div>;
              })}
              {subjects.length === 0 && <p className="py-2 text-sm text-gray-600">No subjects are available.</p>}
            </div>
          </div>}
        </article>)}
      </div>}
  </section>;
}
