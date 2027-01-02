"use client";

import Link from "next/link";
import StudentAnnouncements from "@/components/StudentAnnouncements";
import StudentEnrolments from "@/components/StudentEnrolments";
import StudentExaminations from "@/components/StudentExaminations";
import ResultsTable, { StudentResults } from "@/components/ResultsTable";
import { LoadState, sectionClass, useLoad } from "@/components/ui";

type Profile = { firstName: string; lastName: string; email: string; school: string | null; alExamYear: number | null };
type Resource = { id: string; title: string; fileName: string; filePath: string };

const jumps = [["upcoming", "Upcoming examinations"], ["bookings", "My bookings"], ["results", "Results"], ["resources", "Resources"], ["announcements", "Announcements"], ["subjects", "Subjects"]];

export default function StudentDashboard({ email }: { email: string }) {
  const profile = useLoad<Profile>("/api/student/profile");
  const results = useLoad<StudentResults>("/api/student/results");
  const resources = useLoad<Resource[]>("/api/student/resources");

  return <>
    <header className="on-dark rounded-2xl bg-navy-800 p-6 text-white sm:p-8">
      <p className="text-xs font-semibold uppercase tracking-[0.18em] text-navy-100">Student portal</p>
      <h1 className="mt-2 font-display text-3xl">Student Dashboard</h1>
      <p className="mt-2 break-words text-navy-100">Welcome, {profile.data ? profile.data.firstName : email}.</p>
    </header>
    <nav aria-label="On this page" className="mt-4 flex flex-wrap gap-2">
      {jumps.map(([id, label]) => <a key={id} href={`#${id}`} className="btn-secondary">{label}</a>)}
    </nav>

    <section className={sectionClass}>
      <h2 className="text-xl font-semibold text-navy-900">Student profile</h2>
      <LoadState loading={profile.loading} error={profile.error} onRetry={profile.reload} what="your profile" />
      {profile.data && <dl className="mt-3 grid gap-4 text-sm sm:grid-cols-2 lg:grid-cols-4">
        {([["Name", `${profile.data.firstName} ${profile.data.lastName}`], ["Email", profile.data.email], ["School", profile.data.school || "Not provided"], ["A/L examination year", String(profile.data.alExamYear ?? "Not provided")]]).map(([term, value]) =>
          <div key={term} className="min-w-0"><dt className="text-slate-600">{term}</dt><dd className="break-words font-medium text-slate-900">{value}</dd></div>)}
      </dl>}
    </section>

    <StudentExaminations />

    <section id="results" className={`${sectionClass} scroll-mt-4`}>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-xl font-semibold text-navy-900">Examination results</h2>
        <Link href="/marks" className="text-sm font-medium text-navy-800 underline">View all results</Link>
      </div>
      <LoadState loading={results.loading} error={results.error} onRetry={results.reload} what="results" />
      {results.data && <ResultsTable results={results.data.termResults.slice(0, 5)} />}
    </section>

    <section id="resources" className={`${sectionClass} scroll-mt-4`}>
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-xl font-semibold text-navy-900">Learning resources</h2>
        <Link href="/resources" className="text-sm font-medium text-navy-800 underline">Browse all</Link>
      </div>
      <LoadState loading={resources.loading} error={resources.error} onRetry={resources.reload} what="resources" />
      {resources.data?.length === 0 && <p className="mt-3 text-sm text-slate-600">No published resources are available.</p>}
      <ul className="mt-2 divide-y divide-slate-200">
        {resources.data?.slice(0, 4).map((resource) => <li key={resource.id}><a href={resource.filePath} target="_blank" rel="noopener noreferrer" referrerPolicy="no-referrer" className="block break-words py-3 text-sm text-navy-800 hover:underline">{resource.title} <span className="text-slate-600">· {resource.fileName}</span></a></li>)}
      </ul>
      <p className="mt-2 text-xs text-slate-600">External file access depends on the provider’s sharing permissions.</p>
    </section>

    <div id="announcements" className="scroll-mt-4"><StudentAnnouncements /></div>
    <div id="subjects" className="scroll-mt-4"><StudentEnrolments /></div>
  </>;
}
