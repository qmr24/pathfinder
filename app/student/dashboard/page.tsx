import Link from "next/link";
import { requireRole } from "@/lib/server/auth";
import StudentAttendance from "@/components/StudentAttendance";
import StudentExaminations from "@/components/StudentExaminations";
import StudentEnrolments from "@/components/StudentEnrolments";
import StudentAnnouncements from "@/components/StudentAnnouncements";
import StudentDashboardOverview from "@/components/StudentDashboardOverview";

export const dynamic = "force-dynamic";

export default async function StudentDashboardPage() {
  const user = await requireRole("STUDENT");

  return (
    <div className="flex-1 bg-gray-50 px-4 py-8 sm:px-6 sm:py-12">
      <div className="mx-auto max-w-5xl">
        <p className="text-sm font-medium text-navy-700">STUDENT PORTAL</p>
        <h1 className="mt-2 font-display text-3xl text-navy-900">
          Student Dashboard
        </h1>
        <p className="mt-3 text-gray-600">
          Welcome, {user.email}.
        </p>

        <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
          <h2 className="text-lg font-semibold text-navy-900">
            Your academic workspace
          </h2>
          <p className="mt-2 text-sm text-gray-600">
            Your academic records are linked to your signed-in student account. Results are shown only after publication.
          </p>
          <div className="mt-5 flex flex-wrap gap-3">
            <Link href="/marks" className="rounded bg-navy-800 px-4 py-2 text-sm font-medium text-white hover:bg-navy-900">View published results</Link>
            <Link href="/resources" className="rounded border border-gray-300 px-4 py-2 text-sm font-medium text-navy-800 hover:bg-gray-50">Browse learning resources</Link>
          </div>
        </section>
        <StudentDashboardOverview />
        <StudentExaminations />
        <StudentAttendance />
        <StudentEnrolments />
        <StudentAnnouncements />
      </div>
    </div>
  );
}
