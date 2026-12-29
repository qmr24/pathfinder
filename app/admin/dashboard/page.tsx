import { requireRole } from "@/lib/server/auth";
import AdminAssessments from "@/components/AdminAssessments";
import AdminExaminationResults from "@/components/AdminExaminationResults";
import AdminRegistrationReview from "@/components/AdminRegistrationReview";
import AdminResources from "@/components/AdminResources";
import AdminAnnouncements from "@/components/AdminAnnouncements";
import AdminStudents from "@/components/AdminStudents";

export const dynamic = "force-dynamic";

export default async function AdminDashboardPage() {
  const user = await requireRole("ADMIN");

  return (
    <main className="flex-1 bg-gray-50 px-6 py-12">
      <div className="mx-auto max-w-5xl">
        <p className="text-sm font-medium text-gold-600">ADMIN PORTAL</p>
        <h1 className="mt-2 font-display text-3xl text-navy-900">
          Admin Dashboard
        </h1>
        <p className="mt-3 text-gray-600">
          Welcome, {user.email}.
        </p>

        <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
          <h2 className="text-lg font-semibold text-navy-900">
            Your admin workspace
          </h2>
          <p className="mt-2 text-sm text-gray-600">
            You are signed in with administrator access.
          </p>
        </section>
        <AdminStudents />
        <AdminAssessments />
        <AdminExaminationResults />
        <AdminRegistrationReview />
        <AdminResources />
        <AdminAnnouncements />
      </div>
    </main>
  );
}
