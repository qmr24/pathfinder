"use client";

import { FormEvent, useState } from "react";
import { messageOf, send } from "@/lib/client/api";
import { Field, inputClass, primaryButton, RequiredNote, secondaryButton } from "@/components/ui";

export type ManagedStudent = {
  id: string; email: string; firstName: string; lastName: string;
  phoneNumber: string | null; dateOfBirth: string | null; address: string | null;
  nic: string | null; school: string | null; alExamYear: number | null;
  accountStatus: "PENDING" | "APPROVED" | "REJECTED" | "ACTIVE" | "SUSPENDED"; registeredAt: string;
};

const fields = [
  ["firstName", "First name", "text", 100, true, ""],
  ["lastName", "Last name", "text", 100, true, ""],
  ["nic", "NIC", "text", 12, false, "9 digits then V or X, or 12 digits."],
  ["phoneNumber", "Phone", "tel", 30, false, ""],
  ["school", "School", "text", 200, false, ""],
  ["alExamYear", "A/L examination year", "number", 4, false, "The student’s batch. It decides which batch resources, examinations and assessments they see."],
  ["dateOfBirth", "Date of birth", "date", 10, false, ""],
  ["address", "Address", "text", 500, false, ""],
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
      <button type="button" className={secondaryButton} aria-expanded={editing} onClick={() => setEditing(!editing)}>{editing ? "Cancel editing" : "Edit profile"}</button>
      {student.accountStatus === "ACTIVE" && <button type="button" disabled={busy} className={secondaryButton} onClick={() => setSuspended(true)}>Suspend</button>}
      {student.accountStatus === "SUSPENDED" && <button type="button" disabled={busy} className={secondaryButton} onClick={() => setSuspended(false)}>Reactivate</button>}
      {student.accountStatus === "APPROVED" && <button type="button" disabled={busy} className={secondaryButton} onClick={() => void run(async () => (await send(`/api/admin/students/${student.id}/resend-activation`, "POST")).message ?? "Email sent.")}>Resend activation email</button>}
    </div>
    {editing && <form onSubmit={save} className="mt-3 grid items-start gap-4 sm:grid-cols-2">
      <div className="sm:col-span-2"><RequiredNote /></div>
      {fields.map(([name, label, type, max, required, hint]) => <Field key={name} label={label} hint={hint || undefined}>
        <input name={name} type={type} required={required} maxLength={max} min={type === "number" ? 2000 : undefined} max={type === "number" ? 2100 : undefined} defaultValue={student[name] ?? ""} className={inputClass} />
      </Field>)}
      <div className="sm:col-span-2"><button disabled={busy} className={primaryButton}>{busy ? "Saving…" : "Save profile"}</button></div>
    </form>}
    {message && <p role="status" className="mt-2 text-sm text-gray-700">{message}</p>}
  </div>;
}
