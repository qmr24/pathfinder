"use client";

export default function Error({ reset }: { error: Error & { digest?: string }; reset: () => void }) {
  return (
    <div role="alert" className="mx-auto max-w-md px-6 py-20 text-center">
      <h1 className="font-display text-3xl text-navy-900">Something went wrong</h1>
      <p className="mt-3 text-sm text-gray-600">
        The page could not be loaded. Please try again in a moment.
      </p>
      <button type="button" onClick={reset} className="mt-6 rounded bg-navy-800 px-5 py-2 text-sm font-medium text-white hover:bg-navy-900">
        Try again
      </button>
    </div>
  );
}
