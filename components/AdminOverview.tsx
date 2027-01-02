"use client";

import { Examination, ExamStatus, moment } from "@/lib/client/exams";
import { LoadState, sectionClass, StatCard, useLoad } from "@/components/ui";

type Application = { studentId: string; firstName: string; lastName: string; submittedAt: string };
type Student = { id: string; accountStatus: string };
type Item = { id: string; published: boolean };
type Subject = { id: string; active: boolean };

export default function AdminOverview() {
  const applications = useLoad<Application[]>("/api/admin/registrations/pending");
  const students = useLoad<Student[]>("/api/admin/students");
  const subjects = useLoad<Subject[]>("/api/admin/subjects");
  const exams = useLoad<Examination[]>("/api/admin/examinations");
  const resources = useLoad<Item[]>("/api/admin/resources");
  const announcements = useLoad<Item[]>("/api/admin/announcements");
  const all = [applications, students, subjects, exams, resources, announcements];

  const now = new Date();
  const upcoming = (exams.data?.filter((exam) => (exam.status === "PUBLISHED" || exam.status === "DRAFT") && new Date(exam.endsAt) > now) ?? [])
    .sort((a, b) => a.startsAt.localeCompare(b.startsAt));
  const count = <T,>(data: T[] | null, keep: (item: T) => boolean = () => true) => (data ? data.filter(keep).length : "…");

  const cards = [
    ["#applications", "Pending registrations", count(applications.data)],
    ["#students", "Active students", count(students.data, (student) => student.accountStatus === "ACTIVE")],
    ["#subjects", "Active subjects", count(subjects.data, (subject) => subject.active)],
    ["#examinations", "Upcoming examinations", exams.data ? upcoming.length : "…"],
    ["#resources", "Published resources", count(resources.data, (item) => item.published)],
    ["#announcements", "Published announcements", count(announcements.data, (item) => item.published)],
  ] as const;

  return <>
    <h2 className="sr-only">Dashboard</h2>
    <LoadState loading={false} error={all.map((item) => item.error).find(Boolean) ?? ""} onRetry={() => all.forEach((item) => item.reload())} what="the summary" />
    <div className="mt-6 grid grid-cols-2 gap-3 lg:grid-cols-3">
      {cards.map(([href, label, value]) => <a key={href} href={href} className="block rounded-xl hover:ring-2 hover:ring-navy-200"><StatCard label={label} value={value} /></a>)}
    </div>
    <div className="grid gap-x-6 lg:grid-cols-2">
      <section className={sectionClass}>
        <h3 className="text-lg font-semibold text-navy-900">Latest applications</h3>
        {applications.data?.length === 0 && <p className="mt-3 text-sm text-slate-600">No applications are waiting.</p>}
        <ul className="mt-2 divide-y divide-slate-200">
          {[...(applications.data ?? [])].sort((a, b) => b.submittedAt.localeCompare(a.submittedAt)).slice(0, 5).map((item) => <li key={item.studentId} className="py-3 text-sm">
            <p className="font-medium text-navy-900">{item.firstName} {item.lastName}</p>
            <p className="text-slate-600">Applied {moment(item.submittedAt)}</p>
          </li>)}
        </ul>
        <a href="#applications" className="mt-2 inline-block text-sm font-medium text-navy-800 underline">Review registrations</a>
      </section>
      <section className={sectionClass}>
        <h3 className="text-lg font-semibold text-navy-900">Next examinations</h3>
        {exams.data && upcoming.length === 0 && <p className="mt-3 text-sm text-slate-600">No upcoming examinations.</p>}
        <ul className="mt-2 divide-y divide-slate-200">
          {upcoming.slice(0, 5).map((exam) => <li key={exam.id} className="py-3 text-sm">
            <p className="font-medium text-navy-900"><a className="underline" href={`/admin/examinations/${exam.id}`}>{exam.title}</a> <ExamStatus status={exam.status} /></p>
            <p className="text-slate-600">{moment(exam.startsAt)} · {exam.venue}</p>
          </li>)}
        </ul>
        <a href="#examinations" className="mt-2 inline-block text-sm font-medium text-navy-800 underline">All examinations</a>
      </section>
    </div>
  </>;
}
