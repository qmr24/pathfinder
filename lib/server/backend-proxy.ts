import { NextResponse } from "next/server";

export function backendHeaders(request: Request): Headers {
  const headers = new Headers({
    "Content-Type": "application/json",
  });

  const cookie = request.headers.get("cookie");
  const csrfToken = request.headers.get("X-CSRF-TOKEN");

  if (cookie) {
    headers.set("Cookie", cookie);
  }

  if (csrfToken) {
    headers.set("X-CSRF-TOKEN", csrfToken);
  }

  addClientAddress(request, headers);
  return headers;
}

/**
 * Tells the backend the visitor's address for rate limiting. CLIENT_IP_HEADER must name a header
 * that the hosting platform sets itself; with x-forwarded-for, the last entry is used.
 */
function addClientAddress(request: Request, headers: Headers) {
  const secret = process.env.PROXY_SHARED_SECRET;
  const source = process.env.CLIENT_IP_HEADER;
  if (!secret || !source) return;
  const address = request.headers.get(source)?.split(",").pop()?.trim();
  if (!address) return;
  headers.set("X-Proxy-Secret", secret);
  headers.set("X-Client-IP", address);
}

export function forwardBackendCookies(
  response: Response,
  nextResponse: NextResponse
): NextResponse {
  const cookies = response.headers.getSetCookie();

  for (const cookie of cookies) {
    nextResponse.headers.append("Set-Cookie", cookie);
  }

  return nextResponse;
}

export function getBackendUrl(): string | null {
  return process.env.BACKEND_API_URL?.replace(/\/+$/, "") || null;
}
