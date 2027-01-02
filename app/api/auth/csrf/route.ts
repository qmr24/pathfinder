import { NextResponse } from "next/server";
import {
  forwardBackendCookies,
  getBackendUrl,
} from "@/lib/server/backend-proxy";

export async function GET(request: Request) {
  const backendUrl = getBackendUrl();

  if (!backendUrl) {
    return NextResponse.json(
      { message: "Authentication service is not configured." },
      { status: 500 }
    );
  }

  try {
    const response = await fetch(`${backendUrl}/api/auth/csrf`, {
      method: "GET",
      headers: {
        Cookie: request.headers.get("cookie") || "",
      },
      cache: "no-store",
    });

    const result = await response.json().catch(() => null);

    if (!response.ok || !result) {
      return NextResponse.json(
        { message: "Unable to obtain a security token." },
        { status: response.status || 502 }
      );
    }

    const nextResponse = NextResponse.json(result, {
      status: response.status,
      headers: {
        "Cache-Control": "no-store",
      },
    });

    return forwardBackendCookies(response, nextResponse);
  } catch {
    return NextResponse.json(
      { message: "Unable to connect to the authentication service." },
      { status: 502 }
    );
  }
}
