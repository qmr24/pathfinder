"use client";

export default function Error({ reset }: { error: Error & { digest?: string }; reset: () => void }) {
  return (
    <div role="alert" className="mx-auto max-w-md px-6 py-20 text-center">
      <h1 className="font-display text-3xl text-navy-900">Something went wrong</h1>
      <p className="mt-3 text-sm text-slate-600">
        The page could not be loaded. Please try again in a moment.
      </p>
      <button type="button" onClick={reset} className="btn-primary mt-6">
        Try again
      </button>
    </div>
  );
}
