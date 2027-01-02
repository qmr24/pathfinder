"use client";

import Link from "next/link";
import { dashboardFor, useSession } from "@/components/Session";

/** The main calls to action: apply or sign in for visitors, the dashboard for someone signed in. */
export default function AuthActions({ dark = false }: { dark?: boolean }) {
  const { user, checked } = useSession();
  const primary = dark ? "btn-light px-6 py-3" : "btn-primary px-6 py-3";
  const secondary = dark ? "btn-outline-light px-6 py-3" : "btn-secondary px-6 py-3";

  return <div className="flex min-h-[3rem] flex-wrap gap-3">
    {!checked ? null : user
      ? <Link href={dashboardFor(user.role)} className={primary}>Go to your {user.role === "ADMIN" ? "Admin" : "Student"} Dashboard</Link>
      : <><Link href="/register" className={primary}>Apply to register</Link><Link href="/login" className={secondary}>Student login</Link></>}
  </div>;
}
