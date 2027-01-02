"use client";

import { useEffect, useState } from "react";
import AdminAnnouncements from "@/components/AdminAnnouncements";
import AdminExaminations from "@/components/AdminExaminations";
import AdminOverview from "@/components/AdminOverview";
import AdminRegistrationReview from "@/components/AdminRegistrationReview";
import AdminResources from "@/components/AdminResources";
import AdminStudents from "@/components/AdminStudents";
import AdminSubjects from "@/components/AdminSubjects";

const sections = [
  ["dashboard", "Dashboard", AdminOverview],
  ["applications", "Student registrations", AdminRegistrationReview],
  ["students", "Students", AdminStudents],
  ["subjects", "Subjects", AdminSubjects],
  ["resources", "Resources", AdminResources],
  ["examinations", "Examinations", AdminExaminations],
  ["announcements", "Announcements", AdminAnnouncements],
] as const;

/** One section at a time, so each opens with current data and stays usable on a phone. */
export default function AdminWorkspace() {
  const [active, setActive] = useState<string>("dashboard");

  useEffect(() => {
    const fromHash = () => {
      const id = window.location.hash.slice(1);
      setActive(sections.some(([key]) => key === id) ? id : "dashboard");
    };
    fromHash();
    window.addEventListener("hashchange", fromHash);
    return () => window.removeEventListener("hashchange", fromHash);
  }, []);

  const Section = (sections.find(([key]) => key === active) ?? sections[0])[2];

  return <div className="mt-6 gap-6 lg:grid lg:grid-cols-[14rem_minmax(0,1fr)] lg:items-start">
    <nav aria-label="Admin sections" className="mt-6 flex flex-wrap gap-2 rounded-2xl border border-slate-200 bg-white p-2 shadow-card lg:flex-col lg:gap-1">
      {sections.map(([key, label]) => <a key={key} href={`#${key}`} aria-current={key === active ? "page" : undefined}
        onClick={() => setActive(key)}
        className={`rounded-lg px-3 py-2 text-sm font-medium ${key === active ? "bg-navy-800 text-white" : "text-navy-800 hover:bg-navy-50"}`}>{label}</a>)}
    </nav>
    <div className="min-w-0"><Section /></div>
  </div>;
}
