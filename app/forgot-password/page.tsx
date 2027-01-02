"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import AuthCard from "@/components/AuthCard";
import { messageOf, send } from "@/lib/client/api";

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      setMessage((await send("/api/password-reset/request", "POST", { email })).message ?? "");
    } catch (error) { setMessage(messageOf(error)); } finally { setBusy(false); }
  }

  return <AuthCard title="Forgot your password?" intro="Enter your account email and we will send you a reset link.">
    <form onSubmit={submit} className="space-y-4">
      <label className="block text-sm font-medium text-slate-800">Email address
        <input required type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} className="control" />
      </label>
      <button disabled={busy} className="btn-primary w-full">{busy ? "Sending…" : "Send reset link"}</button>
    </form>
    {message && <p role="status" className="mt-4 text-sm text-slate-700">{message}</p>}
    <Link href="/login" className="mt-6 inline-block text-sm font-medium text-navy-800 underline">Back to sign in</Link>
  </AuthCard>;
}
