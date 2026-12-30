"use client";

import { useEffect, useState } from "react";

type Announcement = { id: string; title: string; content: string; publishedAt: string | null; expiresAt: string | null };

export default function StudentAnnouncements() {
  const [items, setItems] = useState<Announcement[]>([]);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    fetch("/api/student/announcements", { cache: "no-store" })
      .then(async (response) => {
        if (!response.ok) throw new Error();
        setItems(await response.json());
      })
      .catch(() => setError("Unable to load announcements."))
      .finally(() => setLoading(false));
  }, []);

  return <section className="mt-8 rounded-xl border border-gray-200 bg-white p-6">
    <h2 className="text-lg font-semibold text-navy-900">Announcements</h2>
    {loading && <p className="mt-3 text-sm text-gray-600">Loading announcements…</p>}
    {error && <p role="alert" className="mt-3 text-sm text-red-700">{error}</p>}
    {!loading && !error && items.length === 0 && <p className="mt-3 text-sm text-gray-600">No current announcements.</p>}
    <div className="mt-3 divide-y divide-gray-100">
      {items.map((item) => <article key={item.id} className="py-4">
        <h3 className="font-medium text-navy-900">{item.title}</h3>
        {item.publishedAt && <p className="mt-1 text-xs text-gray-600">{new Date(item.publishedAt).toLocaleDateString()}</p>}
        <p className="mt-2 whitespace-pre-wrap text-sm leading-relaxed text-gray-600">{item.content}</p>
      </article>)}
    </div>
  </section>;
}
