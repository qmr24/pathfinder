import Link from "next/link";
import AuthActions from "@/components/AuthActions";
import { BellIcon, BookIcon, CalendarIcon, ChartIcon, ShieldIcon, UsersIcon } from "@/components/Icons";
import { DESCRIPTION, LOGO_PATH, ORGANISATION_NAME, TAGLINE } from "@/lib/site-config";

const features = [
  [CalendarIcon, "Examination enrolment", "See upcoming examinations, check the date, time and venue, and book your seat online."],
  [ChartIcon, "Published results", "View your own marks and grades as soon as they are published."],
  [BookIcon, "Learning resources", "Notes, past papers, model papers and revision material shared for your batch and subjects."],
  [BellIcon, "Announcements", "Notices from the organisation appear on your dashboard."],
] as const;

const steps = [
  ["Apply", "Fill in the registration form with your details."],
  ["Approval", "An administrator reviews your application."],
  ["Activate", "Use the link in your email to create a password."],
  ["Sign in", "Open your dashboard and choose your subjects."],
];

export default function HomePage() {
  return (
    <div>
      <section className="border-b border-slate-200 bg-white">
        <div className="page grid items-center gap-10 py-12 sm:py-16 lg:grid-cols-[1.25fr_1fr]">
          <div>
            <p className="eyebrow">{ORGANISATION_NAME}</p>
            <h1 className="mt-3 font-display text-4xl leading-tight text-navy-900 sm:text-5xl lg:text-6xl">{TAGLINE}</h1>
            <p className="mt-5 max-w-xl text-lg leading-relaxed text-slate-700">{DESCRIPTION}</p>
            <div className="mt-8"><AuthActions /></div>
          </div>
          <img src={LOGO_PATH} alt={`${ORGANISATION_NAME} logo`} width={640} height={640} className="mx-auto w-64 max-w-full sm:w-80 lg:w-full lg:max-w-sm" />
        </div>
      </section>

      <section className="page py-14" aria-labelledby="features">
        <p className="eyebrow">What you get</p>
        <h2 id="features" className="mt-2 font-display text-3xl text-navy-900">Your studies in one place</h2>
        <div className="mt-8 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
          {features.map(([Glyph, title, text]) => <article key={title} className="card">
            <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-navy-50 text-navy-800"><Glyph /></span>
            <h3 className="mt-4 font-semibold text-navy-900">{title}</h3>
            <p className="mt-2 text-sm leading-relaxed text-slate-600">{text}</p>
          </article>)}
        </div>
      </section>

      <section className="page grid gap-5 pb-14 lg:grid-cols-2">
        <article className="card">
          <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-navy-800 text-white"><UsersIcon /></span>
          <h2 className="mt-4 font-display text-2xl text-navy-900">Student management</h2>
          <p className="mt-3 text-sm leading-relaxed text-slate-700">Each student has one reviewed account. Registration, approval, activation and subject enrolment are handled online.</p>
          <ul className="mt-4 space-y-2 text-sm text-slate-700">
            {["Applications reviewed by an administrator", "Subject enrolments you can manage yourself", "Password reset by email"].map((item) =>
              <li key={item} className="flex gap-2"><span className="text-navy-700"><ShieldIcon className="h-5 w-5" /></span>{item}</li>)}
          </ul>
        </article>
        <article className="card">
          <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-navy-800 text-white"><ChartIcon /></span>
          <h2 className="mt-4 font-display text-2xl text-navy-900">Academic information</h2>
          <p className="mt-3 text-sm leading-relaxed text-slate-700">Examinations, bookings and results sit together, so you always know what is coming and how you did.</p>
          <ul className="mt-4 space-y-2 text-sm text-slate-700">
            {["Examinations for your batch and subjects", "A record of every booking you make", "Marks visible only to you, after publication"].map((item) =>
              <li key={item} className="flex gap-2"><span className="text-navy-700"><ShieldIcon className="h-5 w-5" /></span>{item}</li>)}
          </ul>
        </article>
      </section>

      <section className="border-y border-slate-200 bg-white" aria-labelledby="join">
        <div className="page py-14">
          <p className="eyebrow">Getting started</p>
          <h2 id="join" className="mt-2 font-display text-3xl text-navy-900">How to join</h2>
          <ol className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {steps.map(([title, text], index) => <li key={title} className="border-t-4 border-navy-800 pt-4">
              <p className="text-sm font-semibold text-navy-700">Step {index + 1}</p>
              <h3 className="mt-1 font-semibold text-navy-900">{title}</h3>
              <p className="mt-1 text-sm text-slate-600">{text}</p>
            </li>)}
          </ol>
        </div>
      </section>

      <section className="on-dark bg-navy-800 text-white">
        <div className="page flex flex-col items-start justify-between gap-6 py-12 lg:flex-row lg:items-center">
          <div>
            <h2 className="font-display text-3xl">Join the circle</h2>
            <p className="mt-2 text-navy-100">Apply for a student account, or <Link href="/contact" className="font-semibold underline">send us a question</Link>.</p>
          </div>
          <AuthActions dark />
        </div>
      </section>
    </div>
  );
}
