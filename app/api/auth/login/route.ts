import { NextRequest, NextResponse } from "next/server";
import { backendHeaders, forwardBackendCookies, getBackendUrl } from "@/lib/server/backend-proxy";

export async function POST(request: NextRequest) {
  const backendUrl = getBackendUrl();

  if (!backendUrl) {
    return NextResponse.json({ message: "Backend URL is not configured." }, { status: 503 });
  }

  try {
    const response = await fetch(`${backendUrl}/api/auth/login`, {
      method: "POST",
      headers: backendHeaders(request),
      body: await request.text(),
      cache: "no-store",
    });

    const result = new NextResponse(await response.text(), {
      status: response.status,
      headers: {
        "Content-Type": response.headers.get("Content-Type") || "application/json",
        "Cache-Control": "no-store",
      },
    });

    return forwardBackendCookies(response, result);
  } catch {
    return NextResponse.json({ message: "Unable to connect to the authentication service." }, { status: 502 });
  }
}
