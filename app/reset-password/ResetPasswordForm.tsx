"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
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

  return <div className="mx-auto max-w-md px-6 py-16">
    <h1 className="font-display text-3xl text-navy-900">Choose a new password</h1>
    {!token && <p role="alert" className="mt-4 text-sm text-red-700">This reset link is incomplete.</p>}
    {token && !done && <form onSubmit={submit} className="mt-6 space-y-4">
      {([["new-password", "New password", password, setPassword], ["confirm-password", "Confirm password", confirmation, setConfirmation]] as const).map(([id, label, value, set]) =>
        <div key={id}>
          <label htmlFor={id} className="block text-sm font-medium text-gray-700">{label}</label>
          <PasswordInput id={id} required autoComplete="new-password" minLength={12} maxLength={72} value={value} onChange={(event) => set(event.target.value)} className="mt-1 w-full rounded border border-gray-300 px-3 py-2 text-sm" />
        </div>)}
      <p className="text-xs text-gray-600">Use between 12 and 72 characters.</p>
      <button disabled={busy} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50 w-full">{busy ? "Saving…" : "Change password"}</button>
    </form>}
    {message && <p role="status" className="mt-4 text-sm text-gray-700">{message}</p>}
    <Link href={done ? "/login" : "/forgot-password"} className="mt-6 inline-block text-sm font-medium text-navy-800 underline">{done ? "Sign in" : "Request a new link"}</Link>
  </div>;
}
