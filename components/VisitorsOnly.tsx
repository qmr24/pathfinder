"use client";

import Link from "next/link";
import { ReactNode } from "react";
import { dashboardFor, useSession } from "@/components/Session";

/** Replaces a page meant for visitors, such as the application form, for someone signed in. */
export default function VisitorsOnly({ children }: { children: ReactNode }) {
  const { user } = useSession();
  if (!user) return <>{children}</>;
  return <div className="px-4 py-16">
    <div className="card mx-auto max-w-md text-center">
      <h1 className="font-display text-2xl text-navy-900">You are already signed in</h1>
      <p className="mt-3 break-words text-sm text-slate-600">You are using the account {user.email}. Log out first to apply for someone else.</p>
      <Link href={dashboardFor(user.role)} className="btn-primary mt-5">Go to your dashboard</Link>
    </div>
  </div>;
}
