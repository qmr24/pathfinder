"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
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

  return <div className="mx-auto max-w-md px-6 py-16">
    <h1 className="font-display text-3xl text-navy-900">Forgot your password?</h1>
    <p className="mt-3 text-sm text-gray-600">Enter your account email and we will send you a reset link.</p>
    <form onSubmit={submit} className="mt-6 space-y-4">
      <label className="block text-sm font-medium text-gray-700">Email address
        <input required type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} className="mt-1 w-full rounded border border-gray-300 px-3 py-2 text-sm" />
      </label>
      <button disabled={busy} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50 w-full">{busy ? "Sending…" : "Send reset link"}</button>
    </form>
    {message && <p role="status" className="mt-4 text-sm text-gray-700">{message}</p>}
    <Link href="/login" className="mt-6 inline-block text-sm font-medium text-navy-800 underline">Back to sign in</Link>
  </div>;
}
