"use client";

import { FormEvent, useState } from "react";
import { send } from "@/lib/client/api";
import { dangerButton, inputClass, labelClass, LoadState, Notice, primaryButton, secondaryButton, useAction, useLoad } from "@/components/ui";

type Resource = { id: string; title: string; description: string | null; fileName: string; filePath: string; fileType: string; fileSize: number; category: string | null; published: boolean };

const empty = { title: "", fileName: "", filePath: "", fileType: "application/pdf", fileSize: "", category: "notes", description: "" };

export default function AdminResources() {
  const { data, error, loading, reload } = useLoad<Resource[]>("/api/admin/resources");
  const { busy, feedback, run } = useAction();
  const [form, setForm] = useState(empty);
  const [editingId, setEditingId] = useState<string | null>(null);

  const set = (name: keyof typeof empty) => (event: { target: { value: string } }) => setForm({ ...form, [name]: event.target.value });
  function clear() { setEditingId(null); setForm(empty); }

  function save(event: FormEvent) {
    event.preventDefault();
    void run(async () => {
      // Editing keeps the current publication state.
      const published = data?.find((item) => item.id === editingId)?.published ?? false;
      await send(editingId ? `/api/admin/resources/${editingId}` : "/api/admin/resources", editingId ? "PUT" : "POST",
        { ...form, fileSize: Number(form.fileSize), published });
      const text = editingId ? "Resource updated." : "Resource saved as a draft.";
      clear();
      reload();
      return text;
    });
  }

  function edit(resource: Resource) {
    setEditingId(resource.id);
    setForm({ title: resource.title, description: resource.description ?? "", fileName: resource.fileName, filePath: resource.filePath,
      fileType: resource.fileType, fileSize: String(resource.fileSize), category: resource.category ?? "other" });
  }

  function publish(resource: Resource) {
    void run(async () => {
      await send(`/api/admin/resources/${resource.id}/publication`, "PATCH", { published: !resource.published });
      reload();
      return resource.published ? "Resource unpublished." : "Resource published.";
    });
  }

  function remove(resource: Resource) {
    if (!window.confirm(`Remove “${resource.title}” from PathFinder? The externally hosted file will not be deleted.`)) return;
    void run(async () => {
      await send(`/api/admin/resources/${resource.id}`, "DELETE");
      if (editingId === resource.id) clear();
      reload();
      return "Resource removed from PathFinder.";
    });
  }

  return <section className="mt-6 rounded-xl border border-gray-200 bg-white p-4 sm:p-6">
    <h2 className="text-lg font-semibold text-navy-900">Learning resources</h2>
    <p className="mt-2 text-sm text-gray-600">Add an HTTPS link to a file hosted by an external provider. Students also need access under that provider’s sharing settings.</p>
    <form onSubmit={save} className="mt-4 grid gap-3 sm:grid-cols-2">
      <label className={labelClass}>Title<input required maxLength={200} value={form.title} onChange={set("title")} className={inputClass} /></label>
      <label className={labelClass}>File name<input required maxLength={255} value={form.fileName} onChange={set("fileName")} className={inputClass} /></label>
      <label className={`${labelClass} sm:col-span-2`}>External file link<input required type="url" pattern="https://.*" title="Use an https:// link" maxLength={500} value={form.filePath} onChange={set("filePath")} className={inputClass} /></label>
      <label className={labelClass}>File type<input required value={form.fileType} onChange={set("fileType")} className={inputClass} /></label>
      <label className={labelClass}>File size in bytes<input required type="number" min={1} value={form.fileSize} onChange={set("fileSize")} className={inputClass} /></label>
      <label className={labelClass}>Category<select value={form.category} onChange={set("category")} className={inputClass}>
        <option value="notes">Notes</option><option value="past_papers">Past papers</option><option value="model_papers">Model papers</option><option value="revision">Revision</option><option value="other">Other</option>
      </select></label>
      <label className={labelClass}>Description (optional)<textarea maxLength={10000} value={form.description} onChange={set("description")} className={inputClass} /></label>
      <div className="flex gap-2">
        <button disabled={busy} className={primaryButton}>{editingId ? "Update resource" : "Save draft"}</button>
        {editingId && <button type="button" onClick={clear} className={secondaryButton}>Cancel edit</button>}
      </div>
    </form>
    <Notice feedback={feedback} />
    <LoadState loading={loading} error={error} onRetry={reload} what="resources" />
    <ul className="mt-5 divide-y divide-gray-100">
      {data?.map((resource) => <li key={resource.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
        <span className="min-w-0 break-words">{resource.title} · {(resource.category ?? "other").replaceAll("_", " ")} · {resource.published ? "Published" : "Draft"}</span>
        <span className="flex flex-wrap gap-2">
          <button type="button" disabled={busy} aria-label={`Edit ${resource.title}`} onClick={() => edit(resource)} className={secondaryButton}>Edit</button>
          <button type="button" disabled={busy} aria-label={`${resource.published ? "Unpublish" : "Publish"} ${resource.title}`} onClick={() => publish(resource)} className={secondaryButton}>{resource.published ? "Unpublish" : "Publish"}</button>
          <button type="button" disabled={busy} aria-label={`Remove ${resource.title}`} onClick={() => remove(resource)} className={dangerButton}>Remove</button>
        </span>
      </li>)}
    </ul>
    {data?.length === 0 && <p className="py-3 text-sm text-gray-600">No resources have been added.</p>}
  </section>;
}
