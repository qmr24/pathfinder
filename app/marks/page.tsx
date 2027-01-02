"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import ResultsTable, { StudentResults } from "@/components/ResultsTable";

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
    <div className="page max-w-4xl py-12">
      <h1 className="font-display text-4xl text-navy-900">Your results</h1>
      <p className="mt-2 text-slate-600">Published examination marks and grades.</p>

      {loading && <p role="status" className="py-8 text-sm text-slate-600">Loading your results…</p>}

      {!loading && !signedIn && !error && (
        <section className="card mt-8">
          <h2 className="font-semibold text-navy-900">Sign in to view your results</h2>
          <p className="mt-2 text-sm text-slate-600">Results are available only to the student they belong to.</p>
          <Link href="/login" className="btn-primary mt-4">Sign in</Link>
        </section>
      )}

      {error && <p role="alert" className="mt-8 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">{error}</p>}

      {results && (
        <section className="card mt-8">
          <h2 className="text-xl font-semibold text-navy-900">Examinations</h2>
          <ResultsTable results={results.termResults} />
        </section>
      )}
    </div>
  );
}
