/** Sends a state-changing request with a fresh CSRF token and throws the server's message. */
export async function send<T = { message?: string }>(url: string, method: string, body: unknown = {}): Promise<T> {
  const tokenResponse = await fetch("/api/auth/csrf", { cache: "no-store" });
  const csrf = await tokenResponse.json().catch(() => null);
  if (!tokenResponse.ok || !csrf?.token) throw new Error("Could not obtain a security token. Please try again.");
  const response = await fetch(url, {
    method,
    headers: { "Content-Type": "application/json", [csrf.headerName]: csrf.token },
    body: JSON.stringify(body),
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok) {
    const fields = result.fieldErrors ? ` ${Object.values(result.fieldErrors).join(" ")}` : "";
    throw new Error((result.message || "The request failed.") + fields);
  }
  return result as T;
}

export async function getJson<T>(url: string): Promise<T> {
  let response: Response;
  try {
    response = await fetch(url, { cache: "no-store" });
  } catch {
    throw new Error("Unable to reach ELEV8 Circle. Check your connection and try again.");
  }
  if (response.status === 401) throw new Error("Your session has ended. Please sign in again.");
  const result = await response.json().catch(() => null);
  if (!response.ok || result === null) throw new Error(result?.message || "Unable to load this information.");
  return result as T;
}

export const messageOf = (error: unknown) =>
  error instanceof Error ? error.message : "Something went wrong. Please try again.";

/** Converts an ISO timestamp to the local value a datetime-local input expects. */
export function toLocalInput(iso: string | null) {
  if (!iso) return "";
  const date = new Date(iso);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}
