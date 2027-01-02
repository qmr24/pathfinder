import "server-only";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";

export type AuthUser = {
  id: string;
  email: string;
  role: "ADMIN" | "STUDENT";
};

export async function requireRole(
  requiredRole: AuthUser["role"]
): Promise<AuthUser> {
  const backendUrl = process.env.BACKEND_API_URL?.replace(/\/+$/, "");

  if (!backendUrl) {
    throw new Error("BACKEND_API_URL is not configured.");
  }

  const cookieStore = await cookies();
  const cookieHeader = cookieStore.toString();

  if (!cookieHeader) {
    redirect("/login");
  }

  let response: Response;

  try {
    response = await fetch(`${backendUrl}/api/auth/me`, {
      method: "GET",
      headers: {
        Cookie: cookieHeader,
      },
      cache: "no-store",
    });
  } catch {
    throw new Error("Unable to verify the authentication session.");
  }

  if (response.status === 401 || response.status === 403) {
    redirect("/login");
  }

  if (!response.ok) {
    throw new Error("Authentication service could not verify your session.");
  }

  const user = (await response.json()) as AuthUser;

  if (user.role === "ADMIN" && requiredRole === "STUDENT") {
    redirect("/admin/dashboard");
  }

  if (user.role === "STUDENT" && requiredRole === "ADMIN") {
    redirect("/student/dashboard");
  }

  if (user.role !== requiredRole) {
    redirect("/login");
  }

  return user;
}
