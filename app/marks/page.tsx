"use client";

import Link from "next/link";
import { useEffect, useState } from "react";

type MonthlyResult = {
  id: string;
  assessmentTitle: string;
  subjectCode: string;
  subjectName: string;
  year: number;
  month: number;
  assessmentNumber: number;
  marksObtained: number;
  maxMarks: number;
  grade: string | null;
};

type TermResult = {
  id: string;
  examinationTitle: string;
  marksObtained: number;
  maxMarks: number;
  grade: string | null;
};

type StudentResults = {
  monthlyResults: MonthlyResult[];
  termResults: TermResult[];
};

export default function MarksPage() {
  const [results, setResults] = useState<StudentResults | null>(null);
  const [signedIn, setSignedIn] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    async function loadResults() {
      try {
        const response = await fetch("/api/student/results", {
          credentials: "same-origin",
          cache: "no-store",
        });

        if (response.status === 401) {
          if (active) setSignedIn(false);
          return;
        }

        if (response.status === 403) {
          if (active) setError("A student account is required to view results.");
          return;
        }

        if (!response.ok) {
          throw new Error("Unable to load your results right now.");
        }

        const data = (await response.json()) as StudentResults;
        if (active) {
          setSignedIn(true);
          setResults(data);
        }
      } catch {
        if (active) setError("Unable to load your results right now. Please try again later.");
      } finally {
        if (active) setLoading(false);
      }
    }

    void loadResults();
    return () => { active = false; };
  }, []);

  return (
    <div className="mx-auto max-w-4xl px-6 py-16">
      <div className="mb-10">
        <h1 className="mb-2 font-display text-4xl text-navy-900">Your results</h1>
        <p className="text-gray-500">Monthly assessments and term examination results.</p>
      </div>

      {loading && <p className="py-8 text-sm text-gray-500">Loading your results…</p>}

      {!loading && !signedIn && !error && (
        <section className="rounded-lg border border-gray-200 bg-gray-50 p-6">
          <h2 className="font-semibold text-navy-900">Sign in to view your results</h2>
          <p className="mt-2 text-sm text-gray-600">Results are available only to the student they belong to.</p>
          <Link href="/login" className="mt-4 inline-block rounded bg-navy-800 px-5 py-2 text-sm font-medium text-white hover:bg-navy-900">
            Sign in
          </Link>
        </section>
      )}

      {error && <p role="alert" className="rounded border border-red-200 bg-red-50 p-4 text-sm text-red-700">{error}</p>}

      {results && (
        <div className="space-y-10">
          <section>
            <h2 className="mb-4 font-display text-2xl text-navy-900">Monthly assessments</h2>
            {results.monthlyResults.length === 0 ? (
              <p className="py-6 text-center text-sm text-gray-500">No monthly results have been published yet.</p>
            ) : (
              <div className="overflow-x-auto rounded-lg border border-gray-200">
                <table className="w-full text-sm">
                  <thead className="bg-gray-50 text-xs uppercase tracking-wide text-gray-500"><tr>
                    <th className="px-4 py-3 text-left">Assessment</th><th className="px-4 py-3 text-left">Subject</th><th className="px-4 py-3 text-left">Period</th><th className="px-4 py-3 text-center">Marks</th><th className="px-4 py-3 text-center">Grade</th>
                  </tr></thead>
                  <tbody className="divide-y divide-gray-100">{results.monthlyResults.map((mark) => (
                    <tr key={mark.id}>
                      <td className="px-4 py-4 font-medium text-navy-800">{mark.assessmentTitle}</td>
                      <td className="px-4 py-4 text-gray-600">{mark.subjectCode} — {mark.subjectName}</td>
                      <td className="px-4 py-4 text-gray-600">{mark.year}-{String(mark.month).padStart(2, "0")} · #{mark.assessmentNumber}</td>
                      <td className="px-4 py-4 text-center">{mark.marksObtained} / {mark.maxMarks}</td>
                      <td className="px-4 py-4 text-center font-semibold text-navy-700">{mark.grade ?? "—"}</td>
                    </tr>
                  ))}</tbody>
                </table>
              </div>
            )}
          </section>

          <section>
            <h2 className="mb-4 font-display text-2xl text-navy-900">Term examinations</h2>
            {results.termResults.length === 0 ? (
              <p className="py-6 text-center text-sm text-gray-500">No term examination results have been published yet.</p>
            ) : (
              <div className="overflow-x-auto rounded-lg border border-gray-200">
                <table className="w-full text-sm">
                  <thead className="bg-gray-50 text-xs uppercase tracking-wide text-gray-500"><tr>
                    <th className="px-4 py-3 text-left">Examination</th><th className="px-4 py-3 text-center">Marks</th><th className="px-4 py-3 text-center">Grade</th>
                  </tr></thead>
                  <tbody className="divide-y divide-gray-100">{results.termResults.map((mark) => (
                    <tr key={mark.id}>
                      <td className="px-4 py-4 font-medium text-navy-800">{mark.examinationTitle}</td>
                      <td className="px-4 py-4 text-center">{mark.marksObtained} / {mark.maxMarks}</td>
                      <td className="px-4 py-4 text-center font-semibold text-navy-700">{mark.grade ?? "—"}</td>
                    </tr>
                  ))}</tbody>
                </table>
              </div>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
