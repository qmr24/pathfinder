import { requireRole } from "@/lib/server/auth";
import AdminWorkspace from "@/components/AdminWorkspace";

export const dynamic = "force-dynamic";

export default async function AdminDashboardPage() {
  const user = await requireRole("ADMIN");

  return (
    <div className="flex-1 bg-gray-50 px-4 py-8 sm:px-6 sm:py-12">
      <div className="mx-auto max-w-5xl">
        <p className="text-sm font-medium text-navy-700">ADMIN PORTAL</p>
        <h1 className="mt-2 font-display text-3xl text-navy-900">Admin Dashboard</h1>
        <p className="mt-3 break-all text-gray-600">Signed in as {user.email}.</p>
        <AdminWorkspace />
      </div>
    </div>
  );
}
