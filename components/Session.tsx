"use client";

import { createContext, ReactNode, useCallback, useContext, useEffect, useState } from "react";
import { usePathname } from "next/navigation";

export type SessionUser = { id: string; email: string; role: "ADMIN" | "STUDENT" };
type Session = { user: SessionUser | null; checked: boolean; signedOut: () => void };

const SessionContext = createContext<Session>({ user: null, checked: false, signedOut: () => {} });

export const dashboardFor = (role: SessionUser["role"]) => (role === "ADMIN" ? "/admin/dashboard" : "/student/dashboard");

/**
 * Asks the backend who is signed in, again on every page change, so that navigation follows the
 * real session after signing in, signing out, a refresh or an expiry. This only decides what is
 * offered; the backend authorises every request by itself.
 */
export function SessionProvider({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const [user, setUser] = useState<SessionUser | null>(null);
  const [checked, setChecked] = useState(false);

  useEffect(() => {
    let active = true;
    fetch("/api/auth/me", { credentials: "same-origin", cache: "no-store" })
      // The body is read even for a 401: an unread response stays open in the browser.
      .then(async (response) => { const body = await response.json().catch(() => null); return response.ok ? body : null; })
      .then((found) => { if (active) setUser(found && (found.role === "ADMIN" || found.role === "STUDENT") ? found : null); })
      .catch(() => { if (active) setUser(null); })
      .finally(() => { if (active) setChecked(true); });
    return () => { active = false; };
  }, [pathname]);

  const signedOut = useCallback(() => { setUser(null); setChecked(true); }, []);
  return <SessionContext.Provider value={{ user, checked, signedOut }}>{children}</SessionContext.Provider>;
}

export const useSession = () => useContext(SessionContext);
