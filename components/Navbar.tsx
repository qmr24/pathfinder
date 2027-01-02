"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";

type AuthUser = {
  id: string;
  email: string;
  role: "ADMIN" | "STUDENT";
};

type CsrfResponse = {
  token?: string;
  headerName?: string;
};

export default function Navbar() {
  const router = useRouter();
  const pathname = usePathname();

  const [open, setOpen] = useState(false);
  const [user, setUser] = useState<AuthUser | null>(null);
  const [checked, setChecked] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const [logoutError, setLogoutError] = useState("");

  useEffect(() => {
    setOpen(false);
  }, [pathname]);

  useEffect(() => {
    let active = true;

    async function checkAuthentication() {
      try {
        const response = await fetch("/api/auth/me", {
          credentials: "same-origin",
          cache: "no-store",
        });

        if (!response.ok) {
          if (active) setUser(null);
          return;
        }

        const result = (await response.json()) as AuthUser;

        if (active) setUser(result);
      } catch (error) {
        console.error("Authentication check failed:", error);
        if (active) setUser(null);
      } finally {
        if (active) setChecked(true);
      }
    }

    checkAuthentication();

    return () => {
      active = false;
    };
  }, [pathname]);

  async function handleLogout() {
    if (loggingOut) return;

    setLoggingOut(true);
    setLogoutError("");

    try {
      const csrfResponse = await fetch("/api/auth/csrf", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store",
      });

      if (!csrfResponse.ok) {
        throw new Error("Could not obtain the security token.");
      }

      const csrf = (await csrfResponse.json()) as CsrfResponse;

      if (!csrf.token || csrf.headerName !== "X-CSRF-TOKEN") {
        throw new Error("Invalid security token.");
      }

      const response = await fetch("/api/auth/logout", {
        method: "POST",
        credentials: "same-origin",
        headers: {
          [csrf.headerName]: csrf.token,
        },
        cache: "no-store",
      });

      if (!response.ok && response.status !== 204) {
        throw new Error("Logout failed. Please try again.");
      }

      setUser(null);
      setOpen(false);

      router.replace("/");
      router.refresh();
    } catch (error) {
      console.error("Logout error:", error);
      setLogoutError("Unable to log out. Please try again.");
    } finally {
      setLoggingOut(false);
    }
  }

  const links = [
    { href: "/", label: "Home" },
    { href: "/marks", label: "Check Marks" },
    { href: "/resources", label: "Resources" },
    { href: "/about", label: "About" },
    { href: "/contact", label: "Contact" },
    // Only visitors apply. Waiting for the session check avoids showing it to someone signed in.
    ...(checked && !user ? [{ href: "/register", label: "Apply" }] : []),
  ];

  const dashboardLink =
    user?.role === "ADMIN"
      ? "/admin/dashboard"
      : user?.role === "STUDENT"
        ? "/student/dashboard"
        : null;

  return (
    <nav aria-label="Main" className="bg-navy-900 text-white">
      {logoutError && <p role="alert" className="bg-red-700 px-6 py-2 text-center text-sm">{logoutError}</p>}
      <div className="mx-auto flex h-16 max-w-5xl items-center justify-between px-6">
        <Link
          href="/"
          className="font-display text-xl tracking-tight text-gold-400"
        >
          Pathfinder
        </Link>

        <div className="hidden items-center gap-8 md:flex">
          {links.map((link) => (
            <Link
              key={link.href}
              href={link.href}
              aria-current={pathname === link.href ? "page" : undefined}
              className="text-sm text-navy-200 transition-colors hover:text-white"
            >
              {link.label}
            </Link>
          ))}

          {user && dashboardLink ? (
            <>
              <Link
                href={dashboardLink}
                className="text-sm font-semibold text-gold-400 hover:text-white"
              >
                Dashboard
              </Link>
              <button
                onClick={handleLogout}
                disabled={loggingOut}
                className="text-sm font-semibold text-gold-400 hover:text-white disabled:opacity-60"
              >
                {loggingOut ? "Logging out..." : "Logout"}
              </button>
            </>
          ) : (
            <Link
              href="/login"
              className="text-sm font-semibold text-gold-400 hover:text-white"
            >
              Login
            </Link>
          )}
        </div>

        <button
          className="rounded p-2 text-navy-200 hover:text-white md:hidden"
          onClick={() => setOpen(!open)}
          aria-label="Toggle menu"
          aria-expanded={open}
        >
          <svg
            className="h-6 w-6"
            fill="none"
            stroke="currentColor"
            viewBox="0 0 24 24"
          >
            {open ? (
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M6 18L18 6M6 6l12 12"
              />
            ) : (
              <path
                strokeLinecap="round"
                strokeLinejoin="round"
                strokeWidth={2}
                d="M4 6h16M4 12h16M4 18h16"
              />
            )}
          </svg>
        </button>
      </div>

      {open && (
        <div className="flex flex-col gap-4 border-t border-navy-700 px-6 py-4 md:hidden">
          {links.map((link) => (
            <Link
              key={link.href}
              href={link.href}
              aria-current={pathname === link.href ? "page" : undefined}
              className="text-sm text-navy-200 hover:text-white"
              onClick={() => setOpen(false)}
            >
              {link.label}
            </Link>
          ))}

          {user && dashboardLink ? (
            <>
              <Link
                href={dashboardLink}
                className="text-sm font-semibold text-gold-400"
                onClick={() => setOpen(false)}
              >
                Dashboard
              </Link>
              <button
                onClick={handleLogout}
                disabled={loggingOut}
                className="text-left text-sm font-semibold text-gold-400 disabled:opacity-60"
              >
                {loggingOut ? "Logging out..." : "Logout"}
              </button>
            </>
          ) : (
            <Link
              href="/login"
              className="text-sm font-semibold text-gold-400"
              onClick={() => setOpen(false)}
            >
              Login
            </Link>
          )}
        </div>
      )}
    </nav>
  );
}
