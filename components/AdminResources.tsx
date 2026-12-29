"use client";

import { useEffect, useState } from "react";

type Resource = { id: string; title: string; description: string | null; fileName: string; filePath: string; fileType: string; fileSize: number; category: string | null; published: boolean };

export default function AdminResources() {
  const [resources, setResources] = useState<Resource[]>([]);
  const [title, setTitle] = useState("");
  const [fileName, setFileName] = useState("");
  const [filePath, setFilePath] = useState("");
  const [fileType, setFileType] = useState("application/pdf");
  const [fileSize, setFileSize] = useState("");
  const [category, setCategory] = useState("notes");
  const [description, setDescription] = useState("");
  const [message, setMessage] = useState("");
  const [busy, setBusy] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);

  async function load() {
    const response = await fetch("/api/admin/resources", { cache: "no-store" });
    if (!response.ok) throw new Error();
    setResources(await response.json());
  }

  useEffect(() => { void load().catch(() => setMessage("Unable to load resources.")); }, []);

  async function create(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(editingId ? `/api/admin/resources/${editingId}` : "/api/admin/resources", {
        method: editingId ? "PUT" : "POST", headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ title, description, fileName, filePath, fileType, fileSize: Number(fileSize), category, published: false }),
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to save resource.");
      setTitle(""); setDescription(""); setFileName(""); setFilePath(""); setFileSize("");
      setMessage(editingId ? "Resource updated." : "Resource saved as a draft."); setEditingId(null); await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to save resource.");
    } finally { setBusy(false); }
  }

  function edit(resource: Resource) {
    setEditingId(resource.id);
    setTitle(resource.title);
    setDescription(resource.description ?? "");
    setFileName(resource.fileName);
    setFilePath(resource.filePath);
    setFileType(resource.fileType);
    setFileSize(String(resource.fileSize));
    setCategory(resource.category ?? "other");
  }

  async function publish(resource: Resource, published: boolean) {
    setBusy(true); setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(`/api/admin/resources/${resource.id}/publication`, {
        method: "PATCH", headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
        body: JSON.stringify({ published }),
      });
      if (!response.ok) throw new Error("Unable to update resource publication.");
      await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to update resource publication.");
    } finally { setBusy(false); }
  }

  async function remove(resource: Resource) {
    if (!window.confirm(`Remove “${resource.title}” from PathFinder? The externally hosted file will not be deleted.`)) return;
    setBusy(true); setMessage("");
    try {
      const csrfResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
      const csrf = await csrfResponse.json();
      const response = await fetch(`/api/admin/resources/${resource.id}`, {
        method: "DELETE", headers: { [csrf.headerName]: csrf.token },
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(result.message || "Unable to remove this resource.");
      if (editingId === resource.id) { setEditingId(null); setTitle(""); setDescription(""); setFileName(""); setFilePath(""); setFileSize(""); }
      setMessage("Resource removed from PathFinder.");
      await load();
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Unable to remove this resource.");
    } finally { setBusy(false); }
  }

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Learning resources</h2>
    <p className="mt-2 text-sm text-gray-600">Add a valid HTTPS link to a file hosted by an external provider. Students need access according to that provider’s sharing settings.</p>
    <form onSubmit={create} className="mt-4 grid gap-3 sm:grid-cols-2">
      <input required maxLength={200} value={title} onChange={(event) => setTitle(event.target.value)} placeholder="Resource title" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required maxLength={255} value={fileName} onChange={(event) => setFileName(event.target.value)} placeholder="File name" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required type="url" maxLength={500} value={filePath} onChange={(event) => setFilePath(event.target.value)} placeholder="https://… (external file link)" className="rounded border border-gray-300 px-3 py-2 text-sm sm:col-span-2" />
      <input required value={fileType} onChange={(event) => setFileType(event.target.value)} placeholder="File type" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <input required type="number" min={1} value={fileSize} onChange={(event) => setFileSize(event.target.value)} placeholder="File size in bytes" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <select value={category} onChange={(event) => setCategory(event.target.value)} className="rounded border border-gray-300 px-3 py-2 text-sm">
        <option value="notes">Notes</option><option value="past_papers">Past papers</option><option value="model_papers">Model papers</option><option value="revision">Revision</option><option value="other">Other</option>
      </select>
      <textarea maxLength={10000} value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Description" className="rounded border border-gray-300 px-3 py-2 text-sm" />
      <button disabled={busy} className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white disabled:opacity-50">{editingId ? "Update resource" : "Save draft"}</button>
      {editingId && <button type="button" onClick={() => { setEditingId(null); setTitle(""); setDescription(""); setFileName(""); setFilePath(""); setFileSize(""); }} className="rounded border border-gray-300 px-4 py-2 text-sm text-gray-700">Cancel edit</button>}
    </form>
    {message && <p role="status" className="mt-3 text-sm text-gray-600">{message}</p>}
    <div className="mt-5 divide-y divide-gray-100">
      {resources.map((resource) => <div key={resource.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
        <span>{resource.title} · {resource.category ?? "Other"} · {resource.published ? "Published" : "Draft"}</span>
        <div className="flex gap-2">
          <button type="button" disabled={busy} onClick={() => edit(resource)} className="rounded border border-gray-300 px-3 py-1.5 text-xs text-navy-800">Edit</button>
          <button type="button" disabled={busy} onClick={() => void publish(resource, !resource.published)} className="rounded border border-gray-300 px-3 py-1.5 text-xs text-navy-800">{resource.published ? "Unpublish" : "Publish"}</button>
          <button type="button" disabled={busy} onClick={() => void remove(resource)} className="rounded border border-red-200 px-3 py-1.5 text-xs text-red-700">Remove</button>
        </div>
      </div>)}
      {resources.length === 0 && <p className="py-3 text-sm text-gray-500">No resources have been added.</p>}
    </div>
  </section>;
}
