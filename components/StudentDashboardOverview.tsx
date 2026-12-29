"use client";

import { useEffect, useState } from "react";

type Profile = { firstName: string; lastName: string; email: string; school: string | null; alExamYear: number | null };
type Monthly = { id: string; assessmentTitle: string; subjectCode: string; year: number; month: number; marksObtained: number; maxMarks: number };
type Term = { id: string; examinationTitle: string; marksObtained: number; maxMarks: number };
type Results = { monthlyResults: Monthly[]; termResults: Term[] };
type Resource = { id: string; title: string; fileName: string; filePath: string; category: string | null };

export default function StudentDashboardOverview() {
  const [profile, setProfile] = useState<Profile | null>(null);
  const [results, setResults] = useState<Results | null>(null);
  const [resources, setResources] = useState<Resource[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([
      fetch("/api/student/profile", { cache: "no-store" }),
      fetch("/api/student/results", { cache: "no-store" }),
      fetch("/api/student/resources", { cache: "no-store" }),
    ]).then(async ([profileResponse, resultsResponse, resourcesResponse]) => {
      if (!profileResponse.ok || !resultsResponse.ok || !resourcesResponse.ok) {
        throw new Error("Unable to load all dashboard information.");
      }
      const [profileData, resultsData, resourceData] = await Promise.all([
        profileResponse.json(), resultsResponse.json(), resourcesResponse.json(),
      ]);
      if (active) {
        setProfile(profileData);
        setResults(resultsData);
        setResources(resourceData);
      }
    }).catch(() => { if (active) setError("Some dashboard information could not be loaded."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  const marks = results ? [...results.monthlyResults, ...results.termResults] : [];
  const average = marks.length
    ? Math.round(marks.reduce((total, item) => total + (Number(item.marksObtained) / item.maxMarks) * 100, 0) / marks.length)
    : null;

  const bySubject = Object.entries(
    (results?.monthlyResults ?? []).reduce<Record<string, number[]>>((groups, item) => {
      (groups[item.subjectCode] ??= []).push((Number(item.marksObtained) / item.maxMarks) * 100);
      return groups;
    }, {}),
  ).map(([code, scores]) => [code, Math.round(scores.reduce((a, b) => a + b, 0) / scores.length)] as const);

  return <>
    <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
      <h2 className="text-lg font-semibold text-navy-900">Student profile</h2>
      {loading && <p className="mt-3 text-sm text-gray-500">Loading profile and academic summary…</p>}
      {error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
      {profile && <div className="mt-4 grid gap-4 text-sm sm:grid-cols-2">
        <div><p className="text-xs text-gray-500">Name</p><p className="font-medium text-gray-800">{profile.firstName} {profile.lastName}</p></div>
        <div><p className="text-xs text-gray-500">Email</p><p className="text-gray-800">{profile.email}</p></div>
        <div><p className="text-xs text-gray-500">School</p><p className="text-gray-800">{profile.school || "Not provided"}</p></div>
        <div><p className="text-xs text-gray-500">A/L examination year</p><p className="text-gray-800">{profile.alExamYear ?? "Not provided"}</p></div>
      </div>}
    </section>
    <section className="mt-6 rounded-xl border border-gray-200 bg-white p-6">
      <h2 className="text-lg font-semibold text-navy-900">Academic progress</h2>
      {results && <div className="mt-4 grid gap-4 sm:grid-cols-3">
        <div className="rounded-lg bg-navy-50 p-4"><p className="text-xs text-gray-500">Published monthly results</p><p className="mt-1 text-2xl font-semibold text-navy-900">{results.monthlyResults.length}</p></div>
        <div className="rounded-lg bg-navy-50 p-4"><p className="text-xs text-gray-500">Published term results</p><p className="mt-1 text-2xl font-semibold text-navy-900">{results.termResults.length}</p></div>
        <div className="rounded-lg bg-navy-50 p-4"><p className="text-xs text-gray-500">Average of published marks</p><p className="mt-1 text-2xl font-semibold text-navy-900">{average === null ? "—" : `${average}%`}</p></div>
      </div>}
      {bySubject.length > 0 && <ul className="mt-4 space-y-2" aria-label="Average monthly mark by subject">
        {bySubject.map(([code, score]) => <li key={code} className="text-sm text-gray-700">
          <div className="flex justify-between"><span>{code}</span><span>{score}%</span></div>
          <div className="mt-1 h-2 rounded bg-gray-100" aria-hidden="true"><div className="h-2 rounded bg-navy-700" style={{ width: `${score}%` }} /></div>
        </li>)}
      </ul>}
      {results && marks.length === 0 && <p className="mt-3 text-sm text-gray-500">Your published results will appear here when available. Draft marks are not included.</p>}
      {results && results.monthlyResults.slice(0, 3).map((item) => <p key={item.id} className="mt-3 text-sm text-gray-700">{item.subjectCode} · {item.assessmentTitle}: {item.marksObtained}/{item.maxMarks}</p>)}
      <a href="/marks" className="mt-4 inline-block text-sm font-medium text-navy-700 hover:text-navy-900">View all published results →</a>
    </section>
    <section className="mt-6 rounded-xl border border-gray-200 bg-white p-6">
      <div className="flex items-center justify-between gap-3"><h2 className="text-lg font-semibold text-navy-900">Learning resources</h2><a href="/resources" className="text-sm font-medium text-navy-700">Browse all</a></div>
      {resources.length === 0 ? <p className="mt-3 text-sm text-gray-500">No published resources are available.</p> :
        <div className="mt-3 divide-y divide-gray-100">{resources.slice(0, 4).map((resource) => <a key={resource.id} href={resource.filePath} target="_blank" rel="noopener noreferrer" referrerPolicy="no-referrer" className="block py-3 text-sm text-navy-800 hover:underline">{resource.title} <span className="text-gray-500">· {resource.fileName}</span></a>)}</div>}
      <p className="mt-3 text-xs text-gray-500">External file access depends on the provider’s sharing permissions.</p>
    </section>
  </>;
}
