"use client";

import { FormEvent, useState } from "react";
import { send } from "@/lib/client/api";
import { Field, inputClass, Notice, primaryButton, RequiredNote, useAction } from "@/components/ui";

const empty = { fullName: "", email: "", subject: "", message: "", website: "" };

export default function ContactForm() {
  const [form, setForm] = useState(empty);
  const { busy, feedback, run } = useAction();
  const set = (name: keyof typeof empty) => (event: { target: { value: string } }) => setForm({ ...form, [name]: event.target.value });

  function submit(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      const result = await send("/api/contact", "POST", form);
      setForm(empty);
      return result.message || "Thank you. Your message has been sent.";
    });
  }

  return <form onSubmit={submit} className="space-y-4">
    <RequiredNote />
    <div className="grid gap-4 sm:grid-cols-2">
      <Field label="Full name"><input required maxLength={120} autoComplete="name" value={form.fullName} onChange={set("fullName")} className={inputClass} /></Field>
      <Field label="Email address" hint="We reply to this address."><input required type="email" maxLength={255} autoComplete="email" value={form.email} onChange={set("email")} className={inputClass} /></Field>
    </div>
    <Field label="Subject"><input required maxLength={150} value={form.subject} onChange={set("subject")} className={inputClass} /></Field>
    <Field label="Message" hint="Between 10 and 4000 characters. Do not include passwords or ID numbers."><textarea required minLength={10} maxLength={4000} rows={6} value={form.message} onChange={set("message")} className={inputClass} /></Field>
    {/* A trap for automated senders: people never see or fill it. */}
    <div aria-hidden="true" className="absolute -left-[9999px] h-0 w-0 overflow-hidden">
      <label>Leave this empty<input tabIndex={-1} autoComplete="off" name="website" value={form.website} onChange={set("website")} /></label>
    </div>
    <button disabled={busy} className={`${primaryButton} w-full sm:w-auto`}>{busy ? "Sending…" : "Send message"}</button>
    <Notice feedback={feedback} />
  </form>;
}
