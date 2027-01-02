import AuthActions from "@/components/AuthActions";
import { LOGO_PATH, ORGANISATION_NAME, TAGLINE } from "@/lib/site-config";

export const metadata = { title: "About | ELEV8 Circle" };

const subjects = [
  ["ACC", "Accounting"],
  ["ECON", "Economics"],
  ["ICT", "Information & Communication Technology"],
  ["BS", "Business Studies"],
];

export default function AboutPage() {
  return (
    <div>
      <section className="border-b border-slate-200 bg-white">
        <div className="page flex flex-col items-center gap-8 py-12 md:flex-row">
          <img src={LOGO_PATH} alt={`${ORGANISATION_NAME} logo`} width={200} height={200} className="w-44 shrink-0" />
          <div>
            <p className="eyebrow">{TAGLINE}</p>
            <h1 className="mt-2 font-display text-4xl text-navy-900">About {ORGANISATION_NAME}</h1>
            <p className="mt-4 max-w-2xl text-lg leading-relaxed text-slate-700">
              {ORGANISATION_NAME} supports students preparing for the Sri Lankan G.C.E. Advanced Level examination in the Commerce stream.
            </p>
          </div>
        </div>
      </section>
      <div className="page grid gap-5 py-12 md:grid-cols-3">
        {[
          ["Examinations", "Students enrol for examinations online and see their published marks and grades in their own account."],
          ["Resources", "Notes, past papers, model papers and revision material are shared with the students they are meant for. Files are hosted externally, so access depends on each provider’s sharing permissions."],
          ["Privacy", "Students must sign in, and can view only the records linked to their own account."],
        ].map(([title, text]) => <section key={title} className="card">
          <h2 className="font-display text-xl text-navy-900">{title}</h2>
          <p className="mt-3 text-sm leading-relaxed text-slate-600">{text}</p>
        </section>)}
      </div>
      <section className="page pb-12">
        <h2 className="font-display text-2xl text-navy-900">Subjects covered</h2>
        <ul className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {subjects.map(([code, name]) => <li key={code} className="card flex items-center gap-4">
            <span className="rounded-lg bg-navy-800 px-2 py-1 text-xs font-bold text-white">{code}</span>
            <span className="text-sm text-slate-800">{name}</span>
          </li>)}
        </ul>
        <div className="mt-10"><AuthActions /></div>
      </section>
    </div>
  );
}
