"use client";

import { send } from "@/lib/client/api";
import { LoadState, Notice, secondaryButton, useAction, useLoad } from "@/components/ui";

type Booking = { id: string; studentEmail: string; studentName: string; status: string; bookedAt: string };

const labels: Record<string, string> = { BOOKED: "Booked", ATTENDED: "Attended", ABSENT: "Absent", CANCELLED: "Cancelled" };

/** A CSV cell. A leading =, +, - or @ is defused so a spreadsheet never runs it as a formula. */
const cell = (value: string) => `"${(/^[=+\-@\t\r]/.test(value) ? `'${value}` : value).replaceAll('"', '""')}"`;

export default function AdminExamBookings({ examinationId, title, startsAt, cancelled }: { examinationId: string; title: string; startsAt: string; cancelled: boolean }) {
  const url = `/api/admin/examinations/${examinationId}/bookings`;
  const { data, error, loading, reload } = useLoad<Booking[]>(url);
  const { busy, feedback, run } = useAction();
  const started = new Date(startsAt) <= new Date();

  function mark(booking: Booking, status: string) {
    void run(async () => {
      await send(`${url}/${booking.id}`, "PUT", { status });
      reload();
      return `${booking.studentName} marked as ${labels[status].toLowerCase()}.`;
    });
  }

  function exportCsv() {
    const rows = [["Student", "Email", "Status", "Booked at"], ...(data ?? []).map((item) => [item.studentName, item.studentEmail, labels[item.status], item.bookedAt])];
    const link = document.createElement("a");
    link.href = URL.createObjectURL(new Blob([rows.map((row) => row.map(cell).join(",")).join("\r\n")], { type: "text/csv;charset=utf-8" }));
    link.download = `bookings ${title.replace(/[^\p{L}\p{N} _-]/gu, "")}.csv`;
    link.click();
    URL.revokeObjectURL(link.href);
  }

  return <div className="mt-6 border-t border-gray-100 pt-4">
    <div className="flex flex-wrap items-center justify-between gap-2">
      <h3 className="font-medium text-navy-900">Seat bookings{data && ` (${data.filter((item) => item.status !== "CANCELLED").length})`}</h3>
      <span className="flex flex-wrap gap-2">
        <button type="button" className={secondaryButton} onClick={reload}>Refresh bookings</button>
        <button type="button" className={secondaryButton} disabled={!data || data.length === 0} onClick={exportCsv}>Export bookings (CSV)</button>
      </span>
    </div>
    <LoadState loading={loading} error={error} onRetry={reload} what="bookings" />
    <Notice feedback={feedback} />
    {data?.length === 0 && <p className="py-3 text-sm text-gray-600">No bookings yet.</p>}
    <ul className="divide-y divide-gray-100">
      {data?.map((booking) => <li key={booking.id} className="flex flex-wrap items-center justify-between gap-2 py-3 text-sm">
        <span className="min-w-0 break-all">{booking.studentName} ({booking.studentEmail}) · {labels[booking.status]} · booked {new Date(booking.bookedAt).toLocaleString()}</span>
        {started && !cancelled && booking.status !== "CANCELLED" && <span className="flex gap-2">
          <button type="button" disabled={busy || booking.status === "ATTENDED"} aria-label={`Mark ${booking.studentName} attended`} className={secondaryButton} onClick={() => mark(booking, "ATTENDED")}>Attended</button>
          <button type="button" disabled={busy || booking.status === "ABSENT"} aria-label={`Mark ${booking.studentName} absent`} className={secondaryButton} onClick={() => mark(booking, "ABSENT")}>Absent</button>
        </span>}
      </li>)}
    </ul>
    {!started && <p className="mt-2 text-sm text-gray-600">Attendance can be recorded once the examination starts.</p>}
  </div>;
}
