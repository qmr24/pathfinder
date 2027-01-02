import { NextRequest, NextResponse } from "next/server";
import {
  backendHeaders,
  forwardBackendCookies,
  getBackendUrl,
} from "@/lib/server/backend-proxy";

export async function POST(request: NextRequest) {
  const backendUrl = getBackendUrl();

  if (!backendUrl) {
    return NextResponse.json(
      { message: "Backend URL is not configured." },
      { status: 503 }
    );
  }

  try {
    const response = await fetch(`${backendUrl}/api/auth/logout`, {
      method: "POST",
      headers: backendHeaders(request),
      cache: "no-store",
    });

    // HTTP 204 must not contain a response body.
    const result =
      response.status === 204
        ? new NextResponse(null, { status: 204 })
        : new NextResponse(await response.text(), {
            status: response.status,
            headers: {
              "Content-Type":
                response.headers.get("Content-Type") || "application/json",
              "Cache-Control": "no-store",
            },
          });

    result.headers.set("Cache-Control", "no-store");

    return forwardBackendCookies(response, result);
  } catch (error) {
    console.error("[AUTH LOGOUT PROXY ERROR]", error);

    return NextResponse.json(
      { message: "Unable to complete logout. Check the server logs." },
      { status: 502 }
    );
  }
}
