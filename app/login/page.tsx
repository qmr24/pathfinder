"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { useRouter } from "next/navigation";
import PasswordInput from "@/components/PasswordInput";

type AuthUser = {
  id: string;
  email: string;
  role: "ADMIN" | "STUDENT";
};

type CsrfResponse = {
  token?: string;
  headerName?: string;
};

function dashboardFor(role: string) {
  if (role === "ADMIN") return "/admin/dashboard";
  if (role === "STUDENT") return "/student/dashboard";
  return "/";
}

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setLoading(true);

    try {
      const csrfResponse = await fetch("/api/auth/csrf", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store",
      });

      if (!csrfResponse.ok) {
        throw new Error("Could not start a secure login session. Please try again.");
      }

      const csrf: CsrfResponse = await csrfResponse.json();

      if (!csrf.token || csrf.headerName !== "X-CSRF-TOKEN") {
        throw new Error("Could not obtain the security token. Please refresh and try again.");
      }

      const loginResponse = await fetch("/api/auth/login", {
        method: "POST",
        credentials: "same-origin",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({
          email: email.trim(),
          password,
        }),
      });

      const result = await loginResponse.json().catch(() => ({}));

      if (!loginResponse.ok) {
        throw new Error(
          result.message || "Login failed. Check your email and password, and make sure your account is active."
        );
      }

      const user = result as AuthUser;

      if (!user.role || !["ADMIN", "STUDENT"].includes(user.role)) {
        throw new Error("Your account has an unrecognised role. Please contact the administrator.");
      }

      router.replace(dashboardFor(user.role));
      router.refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Something went wrong. Please try again.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="flex-1 bg-gray-50 px-6 py-16">
      <div className="mx-auto max-w-md">
        <div className="rounded-2xl border border-gray-200 bg-white p-8 shadow-sm">
          <div className="mb-8 text-center">
            <Link href="/" className="font-display text-3xl text-navy-900">
              Pathfinder
            </Link>
            <h1 className="mt-5 text-2xl font-semibold text-navy-900">Welcome back</h1>
            <p className="mt-2 text-sm text-gray-600">
              Sign in to access your Pathfinder account.
            </p>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label htmlFor="email" className="mb-2 block text-sm font-medium text-gray-700">
                Email address
              </label>
              <input
                id="email"
                type="email"
                autoComplete="username"
                required
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-4 py-3 text-sm outline-none transition focus:border-navy-700 focus:ring-2 focus:ring-navy-100"
                placeholder="you@example.com"
              />
            </div>

            <div>
              <label htmlFor="password" className="mb-2 block text-sm font-medium text-gray-700">
                Password
              </label>
              <PasswordInput
                id="password"
                autoComplete="current-password"
                required
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                className="w-full rounded-lg border border-gray-300 px-4 py-3 text-sm outline-none transition focus:border-navy-700 focus:ring-2 focus:ring-navy-100"
                placeholder="Enter your password"
              />
            </div>

            {error && (
              <div role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={loading}
              className="w-full rounded-lg bg-navy-900 px-4 py-3 text-sm font-semibold text-white transition hover:bg-navy-800 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {loading ? "Signing in..." : "Sign in"}
            </button>
          </form>

          <p className="mt-4 text-center text-sm">
            <Link href="/forgot-password" className="font-medium text-navy-900 underline">Forgot your password?</Link>
          </p>

          <p className="mt-6 text-center text-sm text-gray-600">
            Don&apos;t have an account?{" "}
            <Link href="/register" className="font-medium text-navy-900 hover:text-gold-600">
              Apply here
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
