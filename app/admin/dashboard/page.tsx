import { requireRole } from "@/lib/server/auth";
import AdminWorkspace from "@/components/AdminWorkspace";

export const dynamic = "force-dynamic";

export default async function AdminDashboardPage() {
  const user = await requireRole("ADMIN");

  return (
    <div className="page py-8 sm:py-12">
      <p className="eyebrow">Admin portal</p>
      <h1 className="mt-2 font-display text-3xl text-navy-900">Admin Dashboard</h1>
      <p className="mt-2 break-all text-sm text-slate-600">Signed in as {user.email}.</p>
      <AdminWorkspace />
    </div>
  );
}
