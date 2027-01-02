"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { usePathname, useRouter } from "next/navigation";
import { dashboardFor, useSession } from "@/components/Session";
import { send, messageOf } from "@/lib/client/api";
import { LOGO_PATH, ORGANISATION_NAME } from "@/lib/site-config";

export default function Navbar() {
  const router = useRouter();
  const pathname = usePathname();
  const { user, checked, signedOut } = useSession();
  const [open, setOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const [logoutError, setLogoutError] = useState("");

  useEffect(() => { setOpen(false); }, [pathname]);

  async function logout() {
    if (loggingOut) return;
    setLoggingOut(true);
    setLogoutError("");
    try {
      await send("/api/auth/logout", "POST");
      signedOut();
      setOpen(false);
      router.replace("/");
      router.refresh();
    } catch (error) {
      setLogoutError(`Unable to log out. ${messageOf(error)}`);
    } finally {
      setLoggingOut(false);
    }
  }

  const links = [
    { href: "/", label: "Home" },
    { href: "/about", label: "About" },
    { href: "/contact", label: "Contact" },
    ...(user?.role === "STUDENT" ? [
      { href: dashboardFor("STUDENT"), label: "Student Dashboard" },
      { href: "/marks", label: "My Results" },
      { href: "/resources", label: "Resources" },
    ] : []),
    ...(user?.role === "ADMIN" ? [{ href: dashboardFor("ADMIN"), label: "Admin Dashboard" }] : []),
  ];

  // Nothing is offered until the session is known, so a signed-in person never sees "Login".
  const account = !checked ? null : user ? (
    <button type="button" onClick={logout} disabled={loggingOut} className="btn-secondary">
      {loggingOut ? "Logging out…" : "Logout"}
    </button>
  ) : (
    <>
      <Link href="/login" className="btn-secondary">Login</Link>
      <Link href="/register" className="btn-primary">Apply / Register</Link>
    </>
  );

  const linkClass = (href: string) => `rounded-lg px-3 py-2 text-sm font-medium ${pathname === href ? "bg-navy-50 text-navy-900" : "text-slate-700 hover:bg-slate-100 hover:text-navy-900"}`;

  return (
    <header className="border-b border-slate-200 bg-white">
      {logoutError && <p role="alert" className="bg-red-700 px-6 py-2 text-center text-sm text-white">{logoutError}</p>}
      <nav aria-label="Main" className="page">
        <div className="flex min-h-[4.5rem] items-center justify-between gap-3 py-2">
          <Link href="/" className="flex shrink-0 items-center gap-3">
            <img src={LOGO_PATH} alt="" width={52} height={52} className="h-[3.25rem] w-[3.25rem]" />
            <span className="font-display text-xl text-navy-900">{ORGANISATION_NAME}</span>
          </Link>
          <div className="hidden flex-1 items-center justify-end gap-1 lg:flex">
            {links.map((link) => <Link key={link.href} href={link.href} aria-current={pathname === link.href ? "page" : undefined} className={linkClass(link.href)}>{link.label}</Link>)}
            <div className="ml-3 flex items-center gap-2">{account}</div>
          </div>
          <button type="button" className="btn-secondary px-3 lg:hidden" onClick={() => setOpen(!open)} aria-label="Toggle menu" aria-expanded={open}>
            <svg aria-hidden="true" className="h-5 w-5" fill="none" stroke="currentColor" strokeWidth={2} strokeLinecap="round" viewBox="0 0 24 24">
              {open ? <path d="M6 18L18 6M6 6l12 12" /> : <path d="M4 6h16M4 12h16M4 18h16" />}
            </svg>
          </button>
        </div>
        {open && (
          <div className="flex flex-col gap-1 border-t border-slate-200 py-3 lg:hidden">
            {links.map((link) => <Link key={link.href} href={link.href} aria-current={pathname === link.href ? "page" : undefined} className={linkClass(link.href)} onClick={() => setOpen(false)}>{link.label}</Link>)}
            <div className="mt-2 flex flex-wrap gap-2">{account}</div>
          </div>
        )}
      </nav>
    </header>
  );
}
