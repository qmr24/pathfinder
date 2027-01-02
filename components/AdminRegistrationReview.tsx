"use client";

import { useState } from "react";
import { send } from "@/lib/client/api";
import { LoadState, matches, Notice, primaryButton, SearchBox, secondaryButton, sectionClass, useAction, useLoad } from "@/components/ui";

type Application = {
  studentId: string; email: string; firstName: string; lastName: string;
  phoneNumber: string | null; dateOfBirth: string | null; address: string | null;
  nic: string | null; school: string | null; alExamYear: number | null;
  submittedAt: string;
};

export default function AdminRegistrationReview() {
  const { data, error, loading, reload } = useLoad<Application[]>("/api/admin/registrations/pending");
  const { busy, feedback, run } = useAction();
  const [query, setQuery] = useState("");
  const shown = data?.filter((item) => matches(query, item.firstName, item.lastName, item.email, item.nic, item.school)) ?? [];

  function review(application: Application, decision: "APPROVED" | "REJECTED") {
    const verb = decision === "APPROVED" ? "Approve" : "Reject";
    if (!window.confirm(`${verb} the application from ${application.email}? This cannot be undone here.`)) return;
    void run(async () => {
      const result = await send(`/api/admin/registrations/${application.studentId}/review`, "POST", { decision, remarks: "" });
      reload();
      return result.message || "Application reviewed.";
    });
  }

  return <section className={sectionClass}>
    <h2 className="text-lg font-semibold text-navy-900">Pending student applications</h2>
    <div className="mt-3"><SearchBox label="Search applications" value={query} onChange={setQuery} placeholder="Search by name, email, NIC or school" /></div>
    <Notice feedback={feedback} />
    <LoadState loading={loading} error={error} onRetry={reload} what="applications" />
    {data && shown.length === 0 && <p className="py-4 text-sm text-slate-600">{data.length === 0 ? "No pending applications." : "No applications match."}</p>}
    <div className="mt-4 divide-y divide-gray-100">
      {shown.map((application) => <article key={application.studentId} className="py-4">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="min-w-0 break-words">
            <h3 className="font-medium text-navy-900">{application.firstName} {application.lastName}</h3>
            <p className="mt-1 text-sm text-gray-600">{application.email}</p>
            <p className="mt-2 text-sm text-gray-600">NIC: {application.nic ?? "—"} · School: {application.school ?? "—"} · A/L year: {application.alExamYear ?? "—"}</p>
            <p className="mt-1 text-sm text-gray-600">Born: {application.dateOfBirth ?? "—"} · Phone: {application.phoneNumber ?? "—"}</p>
            {application.address && <p className="mt-1 text-sm text-gray-600">Address: {application.address}</p>}
            <p className="mt-1 text-sm text-gray-600">Submitted {new Date(application.submittedAt).toLocaleString()}</p>
          </div>
          <div className="flex gap-2">
            <button type="button" disabled={busy} onClick={() => review(application, "APPROVED")} className={primaryButton}>Approve</button>
            <button type="button" disabled={busy} onClick={() => review(application, "REJECTED")} className={secondaryButton}>Reject</button>
          </div>
        </div>
      </article>)}
    </div>
  </section>;
}
