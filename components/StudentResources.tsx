"use client";

import Link from "next/link";
import { useEffect, useState } from "react";

type Resource = {
  id: string; title: string; description: string | null; fileName: string;
  filePath: string; fileSize: number; category: string | null; subjectName: string | null;
};

const categories = ["all", "notes", "past_papers", "model_papers", "revision", "other"];

export default function StudentResources() {
  const [resources, setResources] = useState<Resource[]>([]);
  const [category, setCategory] = useState("all");
  const [loading, setLoading] = useState(true);
  const [signedIn, setSignedIn] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    fetch("/api/student/resources", { cache: "no-store" })
      .then(async (response) => {
        if (response.status === 401) return;
        if (response.status === 403) {
          if (active) setError("A student account is required to access resources.");
          return;
        }
        if (!response.ok) throw new Error();
        if (active) { setSignedIn(true); setResources(await response.json()); }
      })
      .catch(() => { if (active) setError("Unable to load resources right now."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const filtered = resources.filter((resource) => category === "all" || resource.category === category);

  return <div className="mx-auto max-w-5xl px-6 py-16">
    <div className="mb-10">
      <h1 className="mb-2 font-display text-4xl text-navy-900">Study Resources</h1>
      <p className="text-gray-600">Notes, past papers and revision materials published for you, based on your batch and subjects.</p>
      <p className="mt-2 text-sm text-gray-600">PathFinder sign-in controls access to the resource list. Access to each file depends on its sharing permissions with the external provider.</p>
    </div>
    {loading && <p className="py-10 text-center text-sm text-gray-600">Loading resources…</p>}
    {!loading && !signedIn && !error && <section className="rounded-lg border border-gray-200 bg-gray-50 p-6">
      <h2 className="font-semibold text-navy-900">Sign in to access resources</h2>
      <p className="mt-2 text-sm text-gray-600">Published learning resources are available to signed-in students.</p>
      <Link href="/login" className="mt-4 inline-block rounded bg-navy-800 px-5 py-2 text-sm font-medium text-white">Sign in</Link>
    </section>}
    {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
    {signedIn && <>
      <div className="mb-8 flex flex-wrap gap-2">
        {categories.map((item) => <button key={item} type="button" aria-pressed={category === item} onClick={() => setCategory(item)} className={`rounded px-4 py-2 text-sm font-medium ${category === item ? "bg-navy-800 text-white" : "bg-gray-100 text-gray-600 hover:bg-gray-200"}`}>{item.replaceAll("_", " ")}</button>)}
      </div>
      {filtered.length === 0 ? <p className="py-10 text-center text-sm text-gray-600">No resources found for this category.</p> :
        <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">
          {filtered.map((resource) => <article key={resource.id} className="flex flex-col gap-3 rounded-lg border border-gray-200 p-5">
            <span className="self-start rounded bg-navy-50 px-2 py-1 text-xs font-medium text-navy-700">{(resource.category ?? "other").replaceAll("_", " ")}</span>
            <div className="flex-1"><h2 className="font-semibold text-navy-900">{resource.title}</h2>{resource.subjectName && <p className="text-sm text-gray-700">{resource.subjectName}</p>}{resource.description && <p className="mt-1 text-sm leading-relaxed text-gray-600">{resource.description}</p>}</div>
            <a href={resource.filePath} target="_blank" rel="noopener noreferrer" referrerPolicy="no-referrer" className="text-sm font-medium text-navy-700 hover:text-navy-900">Open externally: {resource.fileName}</a>
          </article>)}
        </div>}
    </>}
  </div>;
}
