"use client";

import { FormEvent, useState } from "react";
import { send, toLocalInput } from "@/lib/client/api";
import { Field, inputClass, LoadState, matches, Notice, primaryButton, RequiredNote, SearchBox, secondaryButton, sectionClass, useAction, useLoad } from "@/components/ui";

type Announcement = { id: string; title: string; content: string; published: boolean; expiresAt: string | null };

export default function AdminAnnouncements() {
  const { data, error, loading, reload } = useLoad<Announcement[]>("/api/admin/announcements");
  const { busy, feedback, run } = useAction();
  const [editingId, setEditingId] = useState<string | null>(null);
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [expiresAt, setExpiresAt] = useState("");
  const [query, setQuery] = useState("");
  const shown = data?.filter((item) => matches(query, item.title, item.content)) ?? [];

  function clear() { setEditingId(null); setTitle(""); setContent(""); setExpiresAt(""); }

  function submit(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      await send(editingId ? `/api/admin/announcements/${editingId}` : "/api/admin/announcements", editingId ? "PUT" : "POST",
        { title, content, expiresAt: expiresAt ? new Date(expiresAt).toISOString() : null });
      clear();
      reload();
      return "Announcement saved.";
    });
  }

  function edit(item: Announcement) {
    setEditingId(item.id); setTitle(item.title); setContent(item.content);
    setExpiresAt(toLocalInput(item.expiresAt));
  }

  function setPublished(item: Announcement) {
    void run(async () => {
      await send(`/api/admin/announcements/${item.id}/publication`, "PATCH", { published: !item.published });
      reload();
      return item.published ? "Announcement unpublished." : "Announcement published.";
    });
  }

  return <section className={sectionClass}>
    <h2 className="text-lg font-semibold text-navy-900">Announcements</h2>
    <p className="mt-2 text-sm text-gray-600">Announcements go to all students once published.</p>
    <RequiredNote />
    <form onSubmit={submit} className="mt-4 space-y-4">
      <Field label="Title"><input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="Holiday notice" className={inputClass} /></Field>
      <Field label="Message"><textarea required maxLength={20000} rows={4} value={content} onChange={(event) => setContent(event.target.value)} placeholder="Classes resume on Monday." className={inputClass} /></Field>
      <Field label="Expires at" hint="After this time students no longer see it. Leave empty to keep it."><input type="datetime-local" value={expiresAt} onChange={(event) => setExpiresAt(event.target.value)} className={`${inputClass} sm:w-72`} /></Field>
      <div className="flex gap-2">
        <button disabled={busy} className={primaryButton}>{editingId ? "Update announcement" : "Save draft"}</button>
        {editingId && <button type="button" onClick={clear} className={secondaryButton}>Cancel</button>}
      </div>
    </form>
    <Notice feedback={feedback} />
    <div className="mt-5"><SearchBox label="Search announcements" value={query} onChange={setQuery} placeholder="Search announcements" /></div>
    <LoadState loading={loading} error={error} onRetry={reload} what="announcements" />
    <ul className="mt-5 divide-y divide-gray-100">
      {shown.map((item) => <li key={item.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
        <span className="min-w-0 break-words">{item.title} · {item.published ? "Published" : "Draft"}</span>
        <span className="flex gap-2">
          <button type="button" disabled={busy} aria-label={`Edit ${item.title}`} onClick={() => edit(item)} className={secondaryButton}>Edit</button>
          <button type="button" disabled={busy} aria-label={`${item.published ? "Unpublish" : "Publish"} ${item.title}`} onClick={() => setPublished(item)} className={secondaryButton}>{item.published ? "Unpublish" : "Publish"}</button>
        </span>
      </li>)}
    </ul>
    {data?.length === 0 && <p className="py-3 text-sm text-gray-600">No announcements yet.</p>}
  </section>;
}
