"use client";

import { useEffect, useState } from "react";

type Examination = { id: string; title: string; startsAt: string; venue: string; maxMarks: number };

export default function StudentExaminations() {
  const [items, setItems] = useState<Examination[] | null>(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    fetch("/api/student/examinations", { cache: "no-store" })
      .then(async (response) => {
        if (!response.ok) throw new Error();
        setItems(await response.json());
      })
      .catch(() => setFailed(true));
  }, []);

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Upcoming examinations</h2>
    {failed && <p role="alert" className="mt-3 text-sm text-red-700">Unable to load examinations.</p>}
    {!failed && items === null && <p className="mt-3 text-sm text-gray-600">Loading examinations…</p>}
    {items?.length === 0 && <p className="mt-3 text-sm text-gray-600">No upcoming examinations.</p>}
    <div className="mt-3 divide-y divide-gray-100">
      {items?.map((item) => <article key={item.id} className="py-3">
        <h3 className="font-medium text-navy-900">{item.title}</h3>
        <p className="mt-1 text-sm text-gray-600">{new Date(item.startsAt).toLocaleString()} · {item.venue} · {item.maxMarks} marks</p>
      </article>)}
    </div>
  </section>;
}
