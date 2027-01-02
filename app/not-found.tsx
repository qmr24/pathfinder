import Link from "next/link";

export default function NotFound() {
  return (
    <div className="mx-auto max-w-md px-6 py-20 text-center">
      <h1 className="font-display text-3xl text-navy-900">Page not found</h1>
      <p className="mt-3 text-sm text-gray-600">The page you asked for does not exist.</p>
      <Link href="/" className="mt-6 inline-block rounded bg-navy-800 px-5 py-2 text-sm font-medium text-white hover:bg-navy-900">
        Back to home
      </Link>
    </div>
  );
}
