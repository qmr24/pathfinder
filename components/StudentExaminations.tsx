"use client";

import { send } from "@/lib/client/api";
import { dangerButton, LoadState, Notice, primaryButton, sectionClass, useAction, useLoad } from "@/components/ui";

type Examination = { id: string; title: string; description: string | null; startsAt: string; endsAt: string; venue: string; maxMarks: number; status: string; seatsLeft: number;
  bookingOpen: boolean; bookingOpensAt: string | null; bookingClosesAt: string | null; bookingStatus: string | null; subjectName: string | null };
type Assessment = { id: string; title: string; subjectCode: string; subjectName: string; year: number; month: number; maxMarks: number; assessmentDate: string | null };

const bookingText: Record<string, string> = { BOOKED: "You have a seat.", ATTENDED: "Marked as attended.", ABSENT: "Marked as absent." };
const statusLabel: Record<string, string> = { BOOKED: "Booked", ATTENDED: "Attended", ABSENT: "Absent", CANCELLED: "Cancelled by you" };

const day = (iso: string) => new Date(iso).toLocaleDateString(undefined, { weekday: "short", day: "numeric", month: "short", year: "numeric" });
const time = (iso: string) => new Date(iso).toLocaleTimeString(undefined, { hour: "numeric", minute: "2-digit" });
const moment = (iso: string) => new Date(iso).toLocaleString(undefined, { dateStyle: "medium", timeStyle: "short" });

const hasSeat = (exam: Examination) => exam.bookingStatus !== null && exam.bookingStatus !== "CANCELLED";

function availability(exam: Examination) {
  if (exam.status === "CANCELLED") return "This examination was cancelled.";
  if (hasSeat(exam)) return bookingText[exam.bookingStatus!];
  if (exam.bookingOpen) return exam.seatsLeft > 0 ? `Open, ${exam.seatsLeft} seats left` : "Fully booked";
  if (exam.bookingOpensAt && new Date(exam.bookingOpensAt) > new Date()) return `Enrolment opens ${moment(exam.bookingOpensAt)}`;
  return "Enrolment is closed.";
}

export default function StudentExaminations() {
  const { data, error, loading, reload } = useLoad<Examination[]>("/api/student/examinations");
  const assessments = useLoad<Assessment[]>("/api/student/assessments");
  const { busy, feedback, run } = useAction();

  function change(exam: Examination, method: "POST" | "DELETE") {
    const question = method === "POST"
      ? `Enrol in “${exam.title}” on ${day(exam.startsAt)} at ${time(exam.startsAt)}, ${exam.venue}?`
      : `Cancel your booking for “${exam.title}”?`;
    if (!window.confirm(question)) return;
    void run(async () => {
      try {
        await send(`/api/student/examinations/${exam.id}/booking`, method);
      } finally {
        reload();
      }
      return method === "POST" ? `Seat booked for ${exam.title}.` : `Booking cancelled for ${exam.title}.`;
    });
  }

  const now = new Date();
  const upcoming = data?.filter((exam) => new Date(exam.endsAt) > now) ?? [];
  const booked = data?.filter((exam) => exam.bookingStatus !== null) ?? [];

  return <>
    <section className={sectionClass}>
      <h2 className="text-xl font-semibold text-navy-900">Upcoming examinations</h2>
      <LoadState loading={loading} error={error} onRetry={reload} what="examinations" />
      <Notice feedback={feedback} />
      {data && upcoming.length === 0 && <p className="mt-3 text-sm text-gray-600">No upcoming examinations for your batch and subjects.</p>}
      <div className="mt-3 divide-y divide-gray-100">
        {upcoming.map((exam) => <article key={exam.id} className="py-4">
          <h3 className="text-base font-semibold text-navy-900">{exam.title}</h3>
          {exam.description && <p className="mt-1 text-sm text-gray-700">{exam.description}</p>}
          <dl className="mt-2 grid gap-x-6 gap-y-2 text-sm sm:grid-cols-3">
            {([["Subject", exam.subjectName ?? "General"], ["Date", day(exam.startsAt)], ["Time", `${time(exam.startsAt)} – ${time(exam.endsAt)}`],
              ["Venue", exam.venue], ["Enrol by", moment(exam.bookingClosesAt ?? exam.startsAt)], ["Maximum marks", String(exam.maxMarks)]] as const).map(([term, value]) =>
              <div key={term}><dt className="text-gray-600">{term}</dt><dd className="font-medium text-gray-900">{value}</dd></div>)}
          </dl>
          <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
            <p className="text-sm text-gray-800">{hasSeat(exam) && <span className="mr-2 rounded bg-green-50 px-2 py-0.5 font-medium text-green-800">Enrolled</span>}{availability(exam)}</p>
            {!hasSeat(exam) && exam.bookingOpen && exam.seatsLeft > 0
              && <button type="button" disabled={busy} aria-label={`Enrol in examination ${exam.title}`} className={primaryButton} onClick={() => change(exam, "POST")}>Enrol in Examination</button>}
          </div>
        </article>)}
      </div>
    </section>

    <section className={sectionClass}>
      <h2 className="text-xl font-semibold text-navy-900">My examination bookings</h2>
      {data && booked.length === 0 && <p className="mt-3 text-sm text-gray-600">You have not enrolled in an examination yet.</p>}
      <ul className="mt-3 divide-y divide-gray-100">
        {booked.map((exam) => <li key={exam.id} className="flex flex-wrap items-center justify-between gap-3 py-3 text-sm">
          <div className="min-w-0 break-words">
            <p className="font-medium text-navy-900">{exam.title}</p>
            <p className="text-gray-600">{day(exam.startsAt)}, {time(exam.startsAt)} · {exam.venue}</p>
            <p className="text-gray-800">Booking status: <strong>{exam.status === "CANCELLED" ? "Examination cancelled" : statusLabel[exam.bookingStatus!]}</strong></p>
          </div>
          {exam.status === "PUBLISHED" && exam.bookingStatus === "BOOKED" && new Date(exam.startsAt) > now
            && <button type="button" disabled={busy} aria-label={`Cancel booking for ${exam.title}`} className={dangerButton} onClick={() => change(exam, "DELETE")}>Cancel booking</button>}
        </li>)}
      </ul>
    </section>

    <section className={sectionClass}>
      <h2 className="text-xl font-semibold text-navy-900">Upcoming assessments</h2>
      <p className="mt-2 text-sm text-gray-600">Monthly assessments for your batch and subjects. You do not need to enrol.</p>
      <LoadState loading={assessments.loading} error={assessments.error} onRetry={assessments.reload} what="assessments" />
      {assessments.data?.length === 0 && <p className="mt-3 text-sm text-gray-600">No upcoming assessments.</p>}
      <ul className="mt-3 divide-y divide-gray-100">
        {assessments.data?.map((item) => <li key={item.id} className="py-3 text-sm">
          <p className="font-medium text-navy-900">{item.title}</p>
          <p className="text-gray-600">{item.subjectCode} — {item.subjectName} · {item.assessmentDate ? day(`${item.assessmentDate}T00:00`)
            : new Date(item.year, item.month - 1).toLocaleDateString(undefined, { month: "long", year: "numeric" })} · out of {item.maxMarks} marks</p>
        </li>)}
      </ul>
    </section>
  </>;
}
