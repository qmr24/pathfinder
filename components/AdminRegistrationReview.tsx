"use client";

import { useEffect, useState } from "react";

type Application = {
  studentId: string; email: string; firstName: string; lastName: string;
  phoneNumber: string | null; dateOfBirth: string | null; address: string | null;
  nic: string | null; school: string | null; alExamYear: number | null;
  submittedAt: string;
};

export default function AdminRegistrationReview() {
  const [applications, setApplications] = useState<Application[]>([]);
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);

  async function load() {
    const response = await fetch("/api/admin/registrations/pending", { cache: "no-store" });
    if (!response.ok) throw new Error();
    setApplications(await response.json());
  }

  useEffect(() => { void load().catch(() => setMessage("Unable to load pending applications.")).finally(() => setLoading(false)); }, []);

  async function review(application: Application, decision: "APPROVED" | "REJECTED") {
    const verb = decision === "APPROVED" ? "Approve" : "Reject";
    if (!window.confirm(`${verb} the application from ${application.email}? This cannot be undone here.`)) return;
    setBusyId(application.studentId); setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(`/api/admin/registrations/${application.studentId}/review`, {
        method: "POST", headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ decision, remarks: "" }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to review application.");
      setMessage(result.message || "Application reviewed."); await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to review application.");
    } finally { setBusyId(null); }
  }

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Pending student applications</h2>
    {message && <p role="status" className="mt-3 text-sm text-gray-600">{message}</p>}
    <div className="mt-4 divide-y divide-gray-100">
      {applications.map((application) => <article key={application.studentId} className="py-4">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div>
            <h3 className="font-medium text-navy-900">{application.firstName} {application.lastName}</h3>
            <p className="mt-1 text-sm text-gray-600">{application.email}</p>
            <p className="mt-2 text-xs text-gray-600">NIC: {application.nic ?? "—"} · School: {application.school ?? "—"} · A/L year: {application.alExamYear ?? "—"}</p>
            {application.phoneNumber && <p className="mt-1 text-xs text-gray-500">Phone: {application.phoneNumber}</p>}
          </div>
          <div className="flex gap-2">
            <button type="button" disabled={busyId === application.studentId} onClick={() => void review(application, "APPROVED")} className="rounded bg-navy-800 px-3 py-2 text-xs font-medium text-white disabled:opacity-50">Approve</button>
            <button type="button" disabled={busyId === application.studentId} onClick={() => void review(application, "REJECTED")} className="rounded border border-gray-300 px-3 py-2 text-xs font-medium text-gray-700 disabled:opacity-50">Reject</button>
          </div>
        </div>
      </article>)}
      {applications.length === 0 && <p className="py-4 text-sm text-gray-500">{loading ? "Loading applications…" : "No pending applications."}</p>}
    </div>
  </section>;
}
