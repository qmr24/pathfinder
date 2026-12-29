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

  return headers;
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
