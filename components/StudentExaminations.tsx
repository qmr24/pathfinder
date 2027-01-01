"use client";

import { send } from "@/lib/client/api";
import { dangerButton, LoadState, Notice, primaryButton, useAction, useLoad } from "@/components/ui";

type Examination = { id: string; title: string; startsAt: string; venue: string; maxMarks: number; status: string; seatsLeft: number; bookingOpen: boolean; bookingOpensAt: string | null; bookingStatus: string | null };

const bookingText: Record<string, string> = { BOOKED: "You have a seat.", ATTENDED: "Marked as attended.", ABSENT: "Marked as absent." };

export default function StudentExaminations() {
  const { data, error, loading, reload } = useLoad<Examination[]>("/api/student/examinations");
  const { busy, feedback, run } = useAction();

  function change(exam: Examination, method: "POST" | "DELETE") {
    if (method === "DELETE" && !window.confirm(`Cancel your booking for “${exam.title}”?`)) return;
    void run(async () => {
      try {
        await send(`/api/student/examinations/${exam.id}/booking`, method);
      } finally {
        reload();
      }
      return method === "POST" ? `Seat booked for ${exam.title}.` : `Booking cancelled for ${exam.title}.`;
    });
  }

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Upcoming examinations</h2>
    <LoadState loading={loading} error={error} onRetry={reload} what="examinations" />
    <Notice feedback={feedback} />
    {data?.length === 0 && <p className="mt-3 text-sm text-gray-600">No upcoming examinations.</p>}
    <div className="mt-3 divide-y divide-gray-100">
      {data?.map((exam) => {
        const booked = exam.bookingStatus !== null && exam.bookingStatus !== "CANCELLED";
        return <article key={exam.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
          <div>
            <h3 className="font-medium text-navy-900">{exam.title}</h3>
            <p className="mt-1 text-sm text-gray-600">{new Date(exam.startsAt).toLocaleString()} · {exam.venue} · {exam.maxMarks} marks</p>
            <p className="mt-1 text-sm text-gray-700">{exam.status === "CANCELLED" ? "This examination was cancelled."
              : booked ? bookingText[exam.bookingStatus!]
                : exam.bookingOpen ? (exam.seatsLeft > 0 ? `${exam.seatsLeft} seats left` : "Fully booked")
                  : exam.bookingOpensAt && new Date(exam.bookingOpensAt) > new Date() ? `Booking opens ${new Date(exam.bookingOpensAt).toLocaleString()}` : "Booking is closed."}</p>
          </div>
          {exam.status === "PUBLISHED" && exam.bookingStatus === "BOOKED" && new Date(exam.startsAt) > new Date()
            && <button type="button" disabled={busy} aria-label={`Cancel booking for ${exam.title}`} className={dangerButton} onClick={() => change(exam, "DELETE")}>Cancel booking</button>}
          {!booked && exam.bookingOpen && exam.seatsLeft > 0
            && <button type="button" disabled={busy} aria-label={`Book a seat for ${exam.title}`} className={primaryButton} onClick={() => change(exam, "POST")}>Book a seat</button>}
        </article>;
      })}
    </div>
  </section>;
}
