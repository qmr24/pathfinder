import "server-only";
import { NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

/** Relays a request to the backend path, keeping the session and CSRF headers. */
export async function forward(request: Request, path: string) {
  const backendUrl = getBackendUrl();
  if (!backendUrl) return NextResponse.json({ message: "The service is not configured." }, { status: 503 });
  try {
    const response = await fetch(`${backendUrl}${path}${new URL(request.url).search}`, {
      method: request.method,
      headers: backendHeaders(request),
      ...(request.method === "GET" ? {} : { body: await request.text() }),
      cache: "no-store",
    });
    const result = new NextResponse(response.status === 204 ? null : await response.text(), {
      status: response.status,
      headers: {
        "Content-Type": response.headers.get("Content-Type") || "application/json",
        "Cache-Control": "no-store",
      },
    });
    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the service." }, { status: 502 });
  }
}
