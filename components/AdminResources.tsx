"use client";

import { FormEvent, useState } from "react";
import { send } from "@/lib/client/api";
import AudienceFields, { Audience, describeAudience, Subject, Target, targetBody } from "@/components/AudienceFields";
import { dangerButton, Field, inputClass, LoadState, matches, Notice, primaryButton, RequiredNote, SearchBox, secondaryButton, sectionClass, useAction, useLoad } from "@/components/ui";

type Resource = { id: string; title: string; description: string | null; fileName: string; filePath: string; fileType: string; fileSize: number; category: string | null; published: boolean;
  audience: Audience; subjectId: string | null; subjectName: string | null; batchYear: number | null };

const MB = 1024 * 1024;
const fileTypes: [string, string][] = [
  ["application/pdf", "PDF document"],
  ["application/vnd.openxmlformats-officedocument.wordprocessingml.document", "Word document"],
  ["application/vnd.openxmlformats-officedocument.presentationml.presentation", "PowerPoint slides"],
  ["application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "Excel spreadsheet"],
  ["image/jpeg", "Image"],
  ["video/mp4", "Video"],
  ["text/html", "Web page"],
];
const categories: [string, string][] = [["notes", "Notes"], ["past_papers", "Past papers"], ["model_papers", "Model papers"], ["revision", "Revision"], ["other", "Other"]];

const empty = { title: "", fileName: "", filePath: "", fileType: "application/pdf", fileSize: "", category: "notes", description: "" };
const everyone: Target = { audience: "ALL", subjectId: "", batchYear: "" };

export default function AdminResources() {
  const { data, error, loading, reload } = useLoad<Resource[]>("/api/admin/resources");
  const subjects = useLoad<Subject[]>("/api/admin/subjects");
  const { busy, feedback, run } = useAction();
  const [form, setForm] = useState(empty);
  const [target, setTarget] = useState<Target>(everyone);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [query, setQuery] = useState("");
  const shown = data?.filter((item) => matches(query, item.title, item.category, item.published ? "published" : "draft", item.subjectName)) ?? [];
  const editing = data?.find((item) => item.id === editingId);

  const set = (name: keyof typeof empty) => (event: { target: { value: string } }) => setForm({ ...form, [name]: event.target.value });
  function clear() { setEditingId(null); setForm(empty); setTarget(everyone); }

  function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const publishNow = (event.nativeEvent as SubmitEvent).submitter?.getAttribute("value") === "publish";
    void run(async () => {
      // The size is typed in megabytes; an unchanged value keeps the exact stored byte count.
      const fileSize = editing && form.fileSize === toMegabytes(editing.fileSize) ? editing.fileSize : Math.max(1, Math.round(Number(form.fileSize) * MB));
      // Editing keeps the current publication state.
      const published = editing ? editing.published : publishNow;
      await send(editingId ? `/api/admin/resources/${editingId}` : "/api/admin/resources", editingId ? "PUT" : "POST",
        { ...form, ...targetBody(target), fileSize, published });
      const text = editingId ? "Resource updated." : published ? "Resource published." : "Resource saved as a draft.";
      clear();
      reload();
      return text;
    });
  }

  function edit(resource: Resource) {
    setEditingId(resource.id);
    setForm({ title: resource.title, description: resource.description ?? "", fileName: resource.fileName, filePath: resource.filePath,
      fileType: resource.fileType, fileSize: toMegabytes(resource.fileSize), category: resource.category ?? "other" });
    setTarget({ audience: resource.audience, subjectId: resource.subjectId ?? "", batchYear: resource.batchYear ? String(resource.batchYear) : "" });
  }

  function publish(resource: Resource) {
    void run(async () => {
      await send(`/api/admin/resources/${resource.id}/publication`, "PATCH", { published: !resource.published });
      reload();
      return resource.published ? "Resource unpublished." : "Resource published.";
    });
  }

  function remove(resource: Resource) {
    if (!window.confirm(`Remove “${resource.title}” from ELEV8 Circle? The externally hosted file will not be deleted.`)) return;
    void run(async () => {
      await send(`/api/admin/resources/${resource.id}`, "DELETE");
      if (editingId === resource.id) clear();
      reload();
      return "Resource removed from ELEV8 Circle.";
    });
  }

  const typeOptions: [string, string][] = fileTypes.some(([value]) => value === form.fileType) ? fileTypes : [...fileTypes, [form.fileType, form.fileType]];
  const categoryOptions: [string, string][] = categories.some(([value]) => value === form.category) ? categories : [...categories, [form.category, form.category]];

  return <section className={sectionClass}>
    <h2 className="text-xl font-semibold text-navy-900">Learning resources</h2>
    <p className="mt-2 text-sm text-gray-600">Add an HTTPS link to a file hosted elsewhere, then choose who sees it. ELEV8 Circle only shows the link to those students, but anyone who has the link can open it if the provider’s sharing settings allow.</p>
    <RequiredNote />
    <form onSubmit={save} className="mt-4 grid items-start gap-4 sm:grid-cols-2">
      <Field label="Resource title" className="sm:col-span-2"><input required maxLength={200} value={form.title} onChange={set("title")} placeholder="Accounting revision notes, unit 3" className={inputClass} /></Field>
      <Field label="Description" className="sm:col-span-2" hint="A short note about what is inside."><textarea rows={3} maxLength={10000} value={form.description} onChange={set("description")} className={inputClass} /></Field>
      <Field label="External file link" className="sm:col-span-2" hint="Must start with https://. Check the file’s sharing settings."><input required type="url" pattern="https://.*" title="Use an https:// link" maxLength={500} value={form.filePath} onChange={set("filePath")} placeholder="https://drive.google.com/file/d/…" className={inputClass} /></Field>
      <Field label="File name" hint="Shown on the link students click."><input required maxLength={255} value={form.fileName} onChange={set("fileName")} placeholder="unit-3-notes.pdf" className={inputClass} /></Field>
      <Field label="File type"><select required value={form.fileType} onChange={set("fileType")} className={inputClass}>{typeOptions.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></Field>
      <Field label="File size (MB)" hint="In megabytes, for example 2.5."><input required type="number" min="0.000001" step="any" value={form.fileSize} onChange={set("fileSize")} placeholder="2.5" className={inputClass} /></Field>
      <Field label="Category"><select required value={form.category} onChange={set("category")} className={inputClass}>{categoryOptions.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></Field>
      <AudienceFields value={target} onChange={setTarget} subjects={subjects.data ?? []} />
      <div className="flex flex-wrap gap-2 sm:col-span-2">
        {editingId ? <>
          <button disabled={busy} className={primaryButton}>Update resource</button>
          <button type="button" onClick={clear} className={secondaryButton}>Cancel edit</button>
        </> : <>
          <button disabled={busy} value="publish" className={primaryButton}>Publish resource</button>
          <button disabled={busy} value="draft" className={secondaryButton}>Save draft</button>
        </>}
      </div>
    </form>
    <Notice feedback={feedback} />
    <h3 className="mt-6 text-lg font-medium text-navy-900">All resources</h3>
    <div className="mt-3"><SearchBox label="Search resources" value={query} onChange={setQuery} placeholder="Search by title, category or subject" /></div>
    <LoadState loading={loading} error={error} onRetry={reload} what="resources" />
    <ul className="mt-2 divide-y divide-gray-100">
      {shown.map((resource) => <li key={resource.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
        <span className="min-w-0 break-words">
          <span className="font-medium text-navy-900">{resource.title}</span> · {resource.published ? "Published" : "Draft"}
          <span className="block text-gray-600">For: {describeAudience(resource)} · {(resource.category ?? "other").replaceAll("_", " ")}</span>
        </span>
        <span className="flex flex-wrap gap-2">
          <button type="button" disabled={busy} aria-label={`Edit ${resource.title}`} onClick={() => edit(resource)} className={secondaryButton}>Edit</button>
          <button type="button" disabled={busy} aria-label={`${resource.published ? "Unpublish" : "Publish"} ${resource.title}`} onClick={() => publish(resource)} className={secondaryButton}>{resource.published ? "Unpublish" : "Publish"}</button>
          <button type="button" disabled={busy} aria-label={`Remove ${resource.title}`} onClick={() => remove(resource)} className={dangerButton}>Remove</button>
        </span>
      </li>)}
    </ul>
    {data && shown.length > 0 ? null : data && data.length > 0 ? <p className="py-3 text-sm text-slate-600">No resources match.</p> : null}
    {data?.length === 0 && <p className="py-3 text-sm text-gray-600">No resources yet. Add one with the form above.</p>}
  </section>;
}

const toMegabytes = (bytes: number) => String(Number((bytes / MB).toFixed(6)));
