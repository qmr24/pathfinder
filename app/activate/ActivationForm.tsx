"use client";

import { FormEvent, useState } from "react";
import Link from "next/link";
import PasswordInput from "@/components/PasswordInput";

interface ActivationFormProps {
  token: string | null;
}

export default function ActivationForm({ token }: ActivationFormProps) {
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    setMessage("");
    setSuccess(false);

    if (!token) {
      setMessage("Your activation link is missing its token.");
      return;
    }

    if (password.length < 12 || new TextEncoder().encode(password).length > 72) {
      setMessage("Your password must contain between 12 and 72 characters.");
      return;
    }

    if (password !== confirmPassword) {
      setMessage("Your passwords do not match.");
      return;
    }

    setLoading(true);

    try {
      const csrfResponse = await fetch("/api/auth/csrf", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store",
      });

      if (!csrfResponse.ok) {
        throw new Error("Unable to obtain a security token.");
      }

      const csrf = await csrfResponse.json();

      if (!csrf.token || csrf.headerName !== "X-CSRF-TOKEN") {
        throw new Error("Invalid security token response.");
      }

      const response = await fetch("/api/activation", {
        method: "POST",
        credentials: "same-origin",
        headers: {
          "Content-Type": "application/json",
          [csrf.headerName]: csrf.token,
        },
        body: JSON.stringify({ token, password }),
      });

      const result = await response.json();

      if (!response.ok) {
        setMessage(result.message || "Unable to activate your account.");
        return;
      }

      setSuccess(true);
      setMessage(result.message);
      setPassword("");
      setConfirmPassword("");
    } catch {
      setMessage("Something went wrong. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className="min-h-[75vh] bg-navy-50 px-6 py-16 flex items-center justify-center">
      <div className="w-full max-w-md">
        <div className="bg-white rounded-xl shadow-sm border border-gray-100 p-8 sm:p-10">

          <div className="text-center mb-8">
            <div className="w-14 h-14 rounded-full bg-navy-100 text-navy-800 flex items-center justify-center mx-auto mb-5">
              <svg
                className="w-7 h-7"
                fill="none"
                stroke="currentColor"
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth={1.8}
                  d="M12 15v2m-6 4h12a2 2 0 002-2v-7a2 2 0 00-2-2H6a2 2 0 00-2 2v7a2 2 0 002 2zm10-11V7a4 4 0 00-8 0v3h8z"
                />
              </svg>
            </div>

            <p className="text-navy-700 uppercase tracking-widest text-xs font-semibold mb-3">
              Welcome to Pathfinder
            </p>

            <h1 className="font-display text-3xl text-navy-900 mb-3">
              Activate Your Account
            </h1>

            <p className="text-gray-600 text-sm leading-relaxed">
              Create a secure password to activate your student account.
            </p>
          </div>

          {!success && (
            <form onSubmit={handleSubmit} className="space-y-5">
              <div>
                <label
                  htmlFor="password"
                  className="block text-sm font-medium text-gray-700 mb-2"
                >
                  New Password
                </label>

                <PasswordInput
                  id="password"
                  autoComplete="new-password"
                  required
                  minLength={12}
                  maxLength={72}
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  placeholder="Enter your password"
                  className="w-full border border-gray-300 rounded-lg px-4 py-3 text-sm focus:outline-none focus:ring-2 focus:ring-navy-500 focus:border-transparent"
                />
                <p className="text-xs text-gray-600 mt-2">
                  Use between 12 and 72 characters.
                </p>
              </div>

              <div>
                <label
                  htmlFor="confirmPassword"
                  className="block text-sm font-medium text-gray-700 mb-2"
                >
                  Confirm Password
                </label>

                <PasswordInput
                  id="confirmPassword"
                  autoComplete="new-password"
                  required
                  minLength={12}
                  maxLength={72}
                  value={confirmPassword}
                  onChange={(event) => setConfirmPassword(event.target.value)}
                  placeholder="Re-enter your password"
                  className="w-full border border-gray-300 rounded-lg px-4 py-3 text-sm focus:outline-none focus:ring-2 focus:ring-navy-500 focus:border-transparent"
                />
              </div>

              {message && (
                <div
                  role="alert"
                  className="bg-red-50 border border-red-200 text-red-700 text-sm rounded-lg p-3"
                >
                  {message}
                </div>
              )}

              <button
                type="submit"
                disabled={loading || !token}
                className="w-full bg-navy-900 hover:bg-navy-800 disabled:opacity-50 disabled:cursor-not-allowed text-white font-semibold py-3 rounded-lg transition-colors"
              >
                {loading ? "Activating account..." : "Activate Account"}
              </button>
            </form>
          )}

          {success && (
            <div className="text-center">
              <div className="bg-green-50 border border-green-200 rounded-lg p-4 mb-6">
                <p className="text-green-800 text-sm font-medium">
                  {message}
                </p>
              </div>

              <Link
                href="/login"
                className="inline-block bg-navy-900 hover:bg-navy-800 text-white font-semibold px-8 py-3 rounded-lg transition-colors"
              >
                Sign in
              </Link>
            </div>
          )}

          {!token && !success && (
            <p className="text-center text-xs text-red-600 mt-5">
              This activation link is incomplete. Please contact the administrator.
            </p>
          )}

          <div className="border-t border-gray-100 mt-8 pt-6 text-center">
            <p className="text-xs text-gray-600">
              Your account activation link is valid for 24 hours.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}
