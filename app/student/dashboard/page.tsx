import { requireRole } from "@/lib/server/auth";
import StudentDashboard from "@/components/StudentDashboard";

export const dynamic = "force-dynamic";

export default async function StudentDashboardPage() {
  const user = await requireRole("STUDENT");

  return (
    <div className="page py-8 sm:py-12">
      <StudentDashboard email={user.email} />
    </div>
  );
}
