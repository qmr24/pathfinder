"use client";

import { useEffect, useState } from "react";
import AdminAnnouncements from "@/components/AdminAnnouncements";
import AdminAssessments from "@/components/AdminAssessments";
import AdminAttendance from "@/components/AdminAttendance";
import AdminExaminationResults from "@/components/AdminExaminationResults";
import AdminRegistrationReview from "@/components/AdminRegistrationReview";
import AdminResources from "@/components/AdminResources";
import AdminStudents from "@/components/AdminStudents";

const sections = [
  ["applications", "Applications", AdminRegistrationReview],
  ["students", "Students", AdminStudents],
  ["assessments", "Subjects and assessments", AdminAssessments],
  ["attendance", "Attendance", AdminAttendance],
  ["examinations", "Examinations", AdminExaminationResults],
  ["resources", "Resources", AdminResources],
  ["announcements", "Announcements", AdminAnnouncements],
] as const;

/** One section at a time, so each opens with current data and stays usable on a phone. */
export default function AdminWorkspace() {
  const [active, setActive] = useState<string>("applications");

  useEffect(() => {
    const fromHash = () => {
      const id = window.location.hash.slice(1);
      if (sections.some(([key]) => key === id)) setActive(id);
    };
    fromHash();
    window.addEventListener("hashchange", fromHash);
    return () => window.removeEventListener("hashchange", fromHash);
  }, []);

  const Section = (sections.find(([key]) => key === active) ?? sections[0])[2];

  return <>
    <nav aria-label="Admin sections" className="mt-8 flex flex-wrap gap-2">
      {sections.map(([key, label]) => <a key={key} href={`#${key}`} aria-current={key === active ? "page" : undefined}
        onClick={() => setActive(key)}
        className={`rounded px-4 py-2 text-sm font-medium ${key === active ? "bg-navy-800 text-white" : "border border-gray-300 bg-white text-navy-800 hover:bg-gray-100"}`}>{label}</a>)}
    </nav>
    <Section />
  </>;
}
