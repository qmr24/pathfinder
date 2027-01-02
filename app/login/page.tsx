"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import AuthCard from "@/components/AuthCard";
import PasswordInput from "@/components/PasswordInput";
import { dashboardFor, SessionUser as AuthUser, useSession } from "@/components/Session";

type CsrfResponse = {
  token?: string;
  headerName?: string;
};

export default function LoginPage() {
  const router = useRouter();
  const { user: signedIn } = useSession();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  // Someone who is already signed in has no use for this form.
  useEffect(() => {
    if (signedIn) router.replace(dashboardFor(signedIn.role));
  }, [signedIn, router]);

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
    <AuthCard title="Welcome back" intro="Sign in to your ELEV8 Circle account.">
          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label htmlFor="email" className="block text-sm font-medium text-slate-800">
                Email address
              </label>
              <input
                id="email"
                type="email"
                autoComplete="username"
                required
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                className="control"
                placeholder="you@example.com"
              />
            </div>

            <div>
              <label htmlFor="password" className="block text-sm font-medium text-slate-800">
                Password
              </label>
              <PasswordInput
                id="password"
                autoComplete="current-password"
                required
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                className="control"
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
              className="btn-primary w-full py-3"
            >
              {loading ? "Signing in..." : "Sign in"}
            </button>
          </form>

          <p className="mt-4 text-center text-sm">
            <Link href="/forgot-password" className="font-medium text-navy-800 underline">Forgot your password?</Link>
          </p>

          <p className="mt-4 text-center text-sm text-slate-600">
            Don&apos;t have an account?{" "}
            <Link href="/register" className="font-medium text-navy-800 underline">Apply here</Link>
          </p>
    </AuthCard>
  );
}
