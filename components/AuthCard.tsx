import { ReactNode } from "react";
import { LOGO_PATH, ORGANISATION_NAME } from "@/lib/site-config";

/** The shared frame of the sign-in, activation and password pages. */
export default function AuthCard({ title, intro, children }: { title: string; intro?: ReactNode; children: ReactNode }) {
  return (
    <div className="px-4 py-12 sm:py-16">
      <div className="card mx-auto max-w-md sm:p-8">
        <div className="mb-6 text-center">
          <img src={LOGO_PATH} alt={`${ORGANISATION_NAME} logo`} width={112} height={112} className="mx-auto h-28 w-28" />
          <h1 className="mt-4 font-display text-3xl text-navy-900">{title}</h1>
          {intro && <p className="mt-2 text-sm text-slate-600">{intro}</p>}
        </div>
        {children}
      </div>
    </div>
  );
}
