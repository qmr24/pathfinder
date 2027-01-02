"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import AuthCard from "@/components/AuthCard";
import PasswordInput from "@/components/PasswordInput";
import { messageOf, send } from "@/lib/client/api";

export default function ResetPasswordForm({ token }: { token: string }) {
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [done, setDone] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault(); setMessage("");
    if (password !== confirmation) { setMessage("Your passwords do not match."); return; }
    setBusy(true);
    try {
      setMessage((await send("/api/password-reset/confirm", "POST", { token, password })).message ?? "");
      setDone(true);
    } catch (error) { setMessage(messageOf(error)); } finally { setBusy(false); }
  }

  return <AuthCard title="Choose a new password">
    {!token && <p role="alert" className="mt-4 text-sm text-red-700">This reset link is incomplete.</p>}
    {token && !done && <form onSubmit={submit} className="mt-6 space-y-4">
      {([["new-password", "New password", password, setPassword], ["confirm-password", "Confirm password", confirmation, setConfirmation]] as const).map(([id, label, value, set]) =>
        <div key={id}>
          <label htmlFor={id} className="block text-sm font-medium text-slate-800">{label}</label>
          <PasswordInput id={id} required autoComplete="new-password" minLength={12} maxLength={72} value={value} onChange={(event) => set(event.target.value)} className="control" />
        </div>)}
      <p className="text-xs text-gray-600">Use between 12 and 72 characters.</p>
      <button disabled={busy} className="btn-primary w-full">{busy ? "Saving…" : "Change password"}</button>
    </form>}
    {message && <p role="status" className="mt-4 text-sm text-gray-700">{message}</p>}
    <Link href={done ? "/login" : "/forgot-password"} className="mt-6 inline-block text-sm font-medium text-navy-800 underline">{done ? "Sign in" : "Request a new link"}</Link>
  </AuthCard>;
}
