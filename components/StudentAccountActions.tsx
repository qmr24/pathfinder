"use client";

import { FormEvent, useState } from "react";
import { messageOf, send } from "@/lib/client/api";

export type ManagedStudent = {
  id: string; email: string; firstName: string; lastName: string;
  phoneNumber: string | null; dateOfBirth: string | null; address: string | null;
  nic: string | null; school: string | null; alExamYear: number | null;
  accountStatus: "PENDING" | "APPROVED" | "REJECTED" | "ACTIVE" | "SUSPENDED"; registeredAt: string;
};

const fields = [
  ["firstName", "First name", "text", 100, true],
  ["lastName", "Last name", "text", 100, true],
  ["nic", "NIC", "text", 12, false],
  ["phoneNumber", "Phone", "tel", 30, false],
  ["school", "School", "text", 200, false],
  ["alExamYear", "A/L examination year", "number", 4, false],
  ["dateOfBirth", "Date of birth", "date", 10, false],
  ["address", "Address", "text", 1000, false],
] as const;

export default function StudentAccountActions({ student, onChange }: { student: ManagedStudent; onChange: (next: ManagedStudent) => void }) {
  const [editing, setEditing] = useState(false);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");

  async function run(action: () => Promise<string>) {
    setBusy(true); setMessage("");
    try { setMessage(await action()); } catch (error) { setMessage(messageOf(error)); } finally { setBusy(false); }
  }

  function setSuspended(suspended: boolean) {
    if (suspended && !window.confirm(`Suspend ${student.email}? They will be signed out and unable to sign in.`)) return;
    void run(async () => {
      onChange(await send<ManagedStudent>(`/api/admin/students/${student.id}/status`, "PUT", { suspended }));
      return suspended ? "Student suspended." : "Student reactivated.";
    });
  }

  function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(event.currentTarget)) as Record<string, string>;
    void run(async () => {
      onChange(await send<ManagedStudent>(`/api/admin/students/${student.id}`, "PUT", {
        ...data,
        dateOfBirth: data.dateOfBirth || null,
        alExamYear: data.alExamYear ? Number(data.alExamYear) : null,
      }));
      setEditing(false);
      return "Profile updated.";
    });
  }

  return <div className="mt-4">
    <div className="flex flex-wrap gap-2">
      <button type="button" className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" aria-expanded={editing} onClick={() => setEditing(!editing)}>{editing ? "Cancel editing" : "Edit profile"}</button>
      {student.accountStatus === "ACTIVE" && <button type="button" disabled={busy} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" onClick={() => setSuspended(true)}>Suspend</button>}
      {student.accountStatus === "SUSPENDED" && <button type="button" disabled={busy} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" onClick={() => setSuspended(false)}>Reactivate</button>}
      {student.accountStatus === "APPROVED" && <button type="button" disabled={busy} className="rounded border border-gray-300 px-3 py-1.5 text-xs font-medium text-navy-800 disabled:opacity-50" onClick={() => void run(async () => (await send(`/api/admin/students/${student.id}/resend-activation`, "POST")).message ?? "Email sent.")}>Resend activation email</button>}
    </div>
    {editing && <form onSubmit={save} className="mt-3 grid gap-3 sm:grid-cols-2">
      {fields.map(([name, label, type, max, required]) => <label key={name} className="text-xs text-gray-600">{label}
        <input name={name} type={type} required={required} maxLength={max} min={type === "number" ? 2000 : undefined} max={type === "number" ? 2100 : undefined} defaultValue={student[name] ?? ""} className="mt-1 w-full rounded border border-gray-300 px-3 py-2 text-sm" />
      </label>)}
      <div><button disabled={busy} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">{busy ? "Saving…" : "Save profile"}</button></div>
    </form>}
    {message && <p role="status" className="mt-2 text-sm text-gray-700">{message}</p>}
  </div>;
}
