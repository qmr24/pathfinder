"use client";

import { useEffect, useState } from "react";
import { toLocalInput } from "@/lib/client/api";

type Announcement = { id: string; title: string; content: string; published: boolean; expiresAt: string | null };

export default function AdminAnnouncements() {
  const [items, setItems] = useState<Announcement[]>([]);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [expiresAt, setExpiresAt] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);

  async function load() {
    const response = await fetch("/api/admin/announcements", { cache: "no-store" });
    if (!response.ok) throw new Error();
    setItems(await response.json());
  }
  useEffect(() => { void load().catch(() => setMessage("Unable to load announcements.")); }, []);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      const tokenResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await tokenResponse.json();
      const response = await fetch(editingId ? `/api/admin/announcements/${editingId}` : "/api/admin/announcements", {
        method: editingId ? "PUT" : "POST",
        headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ title, content, expiresAt: expiresAt ? new Date(expiresAt).toISOString() : null }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to save announcement.");
      setTitle(""); setContent(""); setExpiresAt(""); setEditingId(null);
      setMessage("Announcement saved."); await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to save announcement.");
    } finally { setBusy(false); }
  }

  function edit(item: Announcement) {
    setEditingId(item.id); setTitle(item.title); setContent(item.content);
    setExpiresAt(toLocalInput(item.expiresAt));
  }

  async function setPublished(item: Announcement, published: boolean) {
    setBusy(true); setMessage("");
    try {
      const tokenResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await tokenResponse.json();
      const response = await fetch(`/api/admin/announcements/${item.id}/publication`, {
        method: "PATCH", headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ published }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to update announcement.");
      await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to update announcement.");
    } finally { setBusy(false); }
  }

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Announcements</h2>
    <form onSubmit={submit} className="mt-4 space-y-3">
      <input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="Announcement title" className="w-full rounded border border-gray-300 px-3 py-2 text-sm" />
      <textarea required maxLength={20000} rows={4} value={content} onChange={(event) => setContent(event.target.value)} placeholder="Announcement" className="w-full rounded border border-gray-300 px-3 py-2 text-sm" />
      <label className="block text-xs text-gray-600">Expires at (optional)<input type="datetime-local" value={expiresAt} onChange={(event) => setExpiresAt(event.target.value)} className="mt-1 block rounded border border-gray-300 px-3 py-2 text-sm" /></label>
      <button disabled={busy} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">{editingId ? "Update announcement" : "Save draft"}</button>
      {editingId && <button type="button" onClick={() => { setEditingId(null); setTitle(""); setContent(""); setExpiresAt(""); }} className="ml-2 rounded border border-gray-300 px-4 py-2 text-sm">Cancel</button>}
    </form>
    {message && <p role="status" className="mt-3 text-sm text-gray-600">{message}</p>}
    <div className="mt-5 divide-y divide-gray-100">
      {items.map((item) => <div key={item.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
        <span>{item.title} · {item.published ? "Published" : "Draft"}</span>
        <div className="flex gap-2"><button type="button" disabled={busy} onClick={() => edit(item)} className="rounded border border-gray-300 px-3 py-1.5 text-xs">Edit</button><button type="button" disabled={busy} onClick={() => void setPublished(item, !item.published)} className="rounded border border-gray-300 px-3 py-1.5 text-xs">{item.published ? "Unpublish" : "Publish"}</button></div>
      </div>)}
      {items.length === 0 && <p className="py-3 text-sm text-gray-500">No announcements yet.</p>}
    </div>
  </section>;
}
